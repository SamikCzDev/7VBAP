package cz.sportres.service.impl;

import cz.sportres.domain.AppUser;
import cz.sportres.domain.Equipment;
import cz.sportres.domain.EquipmentOrder;
import cz.sportres.domain.Reservation;
import cz.sportres.domain.ReservationStatus;
import cz.sportres.domain.Venue;
import cz.sportres.dto.ReservationItemRequest;
import cz.sportres.dto.ReservationRequest;
import cz.sportres.dto.ReservationResponse;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.ForbiddenOperationException;
import cz.sportres.exception.InvalidRequestException;
import cz.sportres.exception.ResourceNotFoundException;
import cz.sportres.filter.FilterSpecificationFactory;
import cz.sportres.filter.FilterableFields;
import cz.sportres.mapper.ReservationMapper;
import cz.sportres.repository.EquipmentRepository;
import cz.sportres.repository.ReservationRepository;
import cz.sportres.repository.UserRepository;
import cz.sportres.repository.VenueRepository;
import cz.sportres.security.CurrentUser;
import cz.sportres.service.ReservationPriceCalculator;
import cz.sportres.service.ReservationService;
import cz.sportres.service.ReservationValidator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservationServiceImpl implements ReservationService {

    private static final FilterableFields FILTERABLE_FIELDS = FilterableFields.builder()
            .field("id", Long.class)
            .field("status", ReservationStatus.class)
            .field("startTime", LocalDateTime.class)
            .field("endTime", LocalDateTime.class)
            .field("totalPrice", BigDecimal.class)
            .field("venueId", "venue.id", Long.class)
            .field("venueName", "venue.name", String.class)
            .field("city", "venue.city", String.class)
            .field("userEmail", "user.email", String.class)
            .collection("equipment", "items.equipment.name", String.class)
            .build();

    private final ReservationRepository reservationRepository;
    private final VenueRepository venueRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final ReservationValidator validator;
    private final ReservationPriceCalculator priceCalculator;
    private final FilterSpecificationFactory filterFactory;
    private final ReservationMapper reservationMapper;
    private final Clock clock;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  VenueRepository venueRepository,
                                  EquipmentRepository equipmentRepository,
                                  UserRepository userRepository,
                                  ReservationValidator validator,
                                  ReservationPriceCalculator priceCalculator,
                                  FilterSpecificationFactory filterFactory,
                                  ReservationMapper reservationMapper,
                                  Clock clock) {
        this.reservationRepository = reservationRepository;
        this.venueRepository = venueRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.validator = validator;
        this.priceCalculator = priceCalculator;
        this.filterFactory = filterFactory;
        this.reservationMapper = reservationMapper;
        this.clock = clock;
    }

    @Override
    public Page<ReservationResponse> findAll(String filter, Pageable pageable, CurrentUser currentUser) {
        Specification<Reservation> specification = filterFactory.create(filter, FILTERABLE_FIELDS);
        if (!currentUser.isAdmin()) {
            specification = specification.and(ownedBy(currentUser.id()));
        }
        return reservationRepository.findAll(specification, pageable).map(reservationMapper::toResponse);
    }

    @Override
    public ReservationResponse findById(Long id, CurrentUser currentUser) {
        return reservationMapper.toResponse(getAccessibleReservation(id, currentUser));
    }

    @Override
    @Transactional
    public ReservationResponse create(ReservationRequest request, CurrentUser currentUser) {
        AppUser owner = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("User", currentUser.id()));
        Reservation reservation = new Reservation(owner, LocalDateTime.now(clock));
        apply(request, reservation);
        return reservationMapper.toResponse(reservationRepository.save(reservation));
    }

    @Override
    @Transactional
    public ReservationResponse update(Long id, ReservationRequest request, CurrentUser currentUser) {
        Reservation reservation = getAccessibleReservation(id, currentUser);
        requireModifiable(reservation);
        apply(request, reservation);
        return reservationMapper.toResponse(reservation);
    }

    @Override
    @Transactional
    public void cancel(Long id, CurrentUser currentUser) {
        Reservation reservation = getAccessibleReservation(id, currentUser);
        if (reservation.isCancelled()) {
            return;
        }
        requireModifiable(reservation);
        reservation.cancel();
    }

    private void apply(ReservationRequest request, Reservation reservation) {
        Venue venue = venueRepository.findByIdForUpdate(request.venueId())
                .orElseThrow(() -> new ResourceNotFoundException("Venue", request.venueId()));
        LocalDateTime start = request.startTime();
        LocalDateTime end = request.endTime();
        List<EquipmentOrder> orders = toOrders(request.equipment());

        requireOfferedByVenue(venue, orders);
        validator.validateTimeRange(venue, start, end);
        validator.ensureVenueIsFree(venue, start, end, reservation.getId());
        orders.forEach(order -> validator.ensureEquipmentIsAvailable(order, start, end, reservation.getId()));

        reservation.schedule(venue, start, end);
        reservation.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
        reservation.replaceEquipment(orders);
        reservation.setTotalPrice(priceCalculator.calculate(venue, start, end, orders));
    }

    /** Merges repeated items of the same equipment into one. */
    private List<EquipmentOrder> toOrders(List<ReservationItemRequest> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        items.forEach(item -> quantities.merge(item.equipmentId(), item.quantity(), Integer::sum));
        return quantities.entrySet().stream()
                .map(entry -> new EquipmentOrder(getEquipment(entry.getKey()), entry.getValue()))
                .toList();
    }

    private static void requireOfferedByVenue(Venue venue, List<EquipmentOrder> orders) {
        orders.stream()
                .map(EquipmentOrder::equipment)
                .filter(equipment -> !venue.offers(equipment))
                .findFirst()
                .ifPresent(equipment -> {
                    throw new InvalidRequestException("equipment", "Equipment '" + equipment.getName()
                            + "' is not offered by venue '" + venue.getName() + "'");
                });
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Equipment", id));
    }

    private Reservation getAccessibleReservation(Long id, CurrentUser currentUser) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
        if (!currentUser.isAdmin() && !reservation.isOwnedBy(currentUser.id())) {
            throw new ForbiddenOperationException("You cannot access another user's reservation");
        }
        return reservation;
    }

    private void requireModifiable(Reservation reservation) {
        if (reservation.isCancelled()) {
            throw new ConflictException("A cancelled reservation cannot be changed");
        }
        if (!reservation.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new ConflictException("A reservation that has already started cannot be changed or cancelled");
        }
    }

    private static Specification<Reservation> ownedBy(Long userId) {
        return (root, query, builder) -> builder.equal(root.get("user").get("id"), userId);
    }
}
