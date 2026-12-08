package cz.sportres.service.impl;

import cz.sportres.domain.Equipment;
import cz.sportres.domain.Sport;
import cz.sportres.domain.SurfaceType;
import cz.sportres.domain.Venue;
import cz.sportres.dto.TimeSlotResponse;
import cz.sportres.dto.VenueAvailabilityResponse;
import cz.sportres.dto.VenueRequest;
import cz.sportres.dto.VenueResponse;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.InvalidRequestException;
import cz.sportres.exception.ResourceNotFoundException;
import cz.sportres.filter.FilterSpecificationFactory;
import cz.sportres.filter.FilterableFields;
import cz.sportres.mapper.ReservationMapper;
import cz.sportres.mapper.VenueMapper;
import cz.sportres.repository.EquipmentRepository;
import cz.sportres.repository.ReservationRepository;
import cz.sportres.repository.SportRepository;
import cz.sportres.repository.VenueRepository;
import cz.sportres.service.VenueService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VenueServiceImpl implements VenueService {

    private static final FilterableFields FILTERABLE_FIELDS = FilterableFields.builder()
            .field("id", Long.class)
            .field("name", String.class)
            .field("address", String.class)
            .field("city", String.class)
            .field("surface", SurfaceType.class)
            .field("indoor", Boolean.class)
            .field("capacity", Integer.class)
            .field("hourlyPrice", BigDecimal.class)
            .field("opensAt", LocalTime.class)
            .field("closesAt", LocalTime.class)
            .collection("sports", "sports.name", String.class)
            .collection("equipment", "equipment.name", String.class)
            .build();

    private final VenueRepository venueRepository;
    private final SportRepository sportRepository;
    private final EquipmentRepository equipmentRepository;
    private final ReservationRepository reservationRepository;
    private final FilterSpecificationFactory filterFactory;
    private final VenueMapper venueMapper;
    private final ReservationMapper reservationMapper;

    public VenueServiceImpl(VenueRepository venueRepository, SportRepository sportRepository,
                            EquipmentRepository equipmentRepository,
                            ReservationRepository reservationRepository,
                            FilterSpecificationFactory filterFactory, VenueMapper venueMapper,
                            ReservationMapper reservationMapper) {
        this.venueRepository = venueRepository;
        this.sportRepository = sportRepository;
        this.equipmentRepository = equipmentRepository;
        this.reservationRepository = reservationRepository;
        this.filterFactory = filterFactory;
        this.venueMapper = venueMapper;
        this.reservationMapper = reservationMapper;
    }

    @Override
    public Page<VenueResponse> findAll(String filter, Pageable pageable) {
        return venueRepository.findAll(filterFactory.<Venue>create(filter, FILTERABLE_FIELDS), pageable)
                .map(venueMapper::toResponse);
    }

    @Override
    public VenueResponse findById(Long id) {
        return venueMapper.toResponse(getVenue(id));
    }

    @Override
    public VenueAvailabilityResponse getAvailability(Long id, LocalDate date) {
        Venue venue = getVenue(id);
        List<TimeSlotResponse> occupied = reservationRepository
                .findConfirmedBetween(id, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream()
                .map(reservationMapper::toTimeSlot)
                .toList();
        return new VenueAvailabilityResponse(id, date, venue.getOpensAt(), venue.getClosesAt(), occupied);
    }

    @Override
    @Transactional
    public VenueResponse create(VenueRequest request) {
        Venue venue = new Venue();
        apply(request, venue);
        return venueMapper.toResponse(venueRepository.save(venue));
    }

    @Override
    @Transactional
    public VenueResponse update(Long id, VenueRequest request) {
        Venue venue = getVenue(id);
        apply(request, venue);
        return venueMapper.toResponse(venue);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Venue venue = getVenue(id);
        if (reservationRepository.existsByVenueId(id)) {
            throw new ConflictException(
                    "Venue '" + venue.getName() + "' cannot be deleted, it has reservations");
        }
        venueRepository.delete(venue);
    }

    private void apply(VenueRequest request, Venue venue) {
        if (!request.closesAt().isAfter(request.opensAt())) {
            throw new InvalidRequestException("closesAt", "Closing time must be after opening time");
        }
        venue.setName(request.name().trim());
        venue.setAddress(request.address().trim());
        venue.setCity(request.city().trim());
        venue.setSurface(request.surface());
        venue.setIndoor(request.indoor());
        venue.setCapacity(request.capacity());
        venue.setHourlyPrice(request.hourlyPrice());
        venue.setOpeningHours(request.opensAt(), request.closesAt());
        venue.replaceSports(loadSports(request.sportIds()));
        venue.replaceEquipment(loadEquipment(request.equipmentIds()));
    }

    private List<Sport> loadSports(Set<Long> sportIds) {
        List<Sport> sports = sportRepository.findAllById(sportIds);
        if (sports.size() != sportIds.size()) {
            Set<Long> foundIds = Set.copyOf(sports.stream().map(Sport::getId).toList());
            Long missingId = sportIds.stream().filter(id -> !foundIds.contains(id)).findFirst().orElseThrow();
            throw new ResourceNotFoundException("Sport", missingId);
        }
        return sports;
    }

    private List<Equipment> loadEquipment(Set<Long> equipmentIds) {
        List<Equipment> equipment = equipmentRepository.findAllById(equipmentIds);
        if (equipment.size() != equipmentIds.size()) {
            Set<Long> foundIds = Set.copyOf(equipment.stream().map(Equipment::getId).toList());
            Long missingId = equipmentIds.stream().filter(id -> !foundIds.contains(id)).findFirst().orElseThrow();
            throw new ResourceNotFoundException("Equipment", missingId);
        }
        return equipment;
    }

    private Venue getVenue(Long id) {
        return venueRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Venue", id));
    }
}
