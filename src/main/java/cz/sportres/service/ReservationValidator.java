package cz.sportres.service;

import cz.sportres.domain.EquipmentOrder;
import cz.sportres.domain.Venue;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.InvalidRequestException;
import cz.sportres.repository.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/** Business rules every new or updated reservation must satisfy. */
@Component
public class ReservationValidator {

    static final Duration MIN_DURATION = Duration.ofMinutes(30);

    private final ReservationRepository reservationRepository;
    private final Clock clock;

    public ReservationValidator(ReservationRepository reservationRepository, Clock clock) {
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    public void validateTimeRange(Venue venue, LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new InvalidRequestException("endTime", "Reservation must end after it starts");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidRequestException("startTime", "Reservation must start in the future");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new InvalidRequestException("endTime", "Reservation must start and end on the same day");
        }
        if (Duration.between(start, end).compareTo(MIN_DURATION) < 0) {
            throw new InvalidRequestException("endTime",
                    "Reservation must last at least " + MIN_DURATION.toMinutes() + " minutes");
        }
        if (start.toLocalTime().isBefore(venue.getOpensAt()) || end.toLocalTime().isAfter(venue.getClosesAt())) {
            throw new InvalidRequestException("startTime", "Reservation must be within opening hours "
                    + venue.getOpensAt() + "-" + venue.getClosesAt());
        }
    }

    /**
     * @param excludedReservationId the reservation being updated, ignored by the check; {@code null} for a new one
     */
    public void ensureVenueIsFree(Venue venue, LocalDateTime start, LocalDateTime end,
                                  Long excludedReservationId) {
        if (reservationRepository.existsOverlapping(venue.getId(), start, end, excludedReservationId)) {
            throw new ConflictException("The venue is already booked at the requested time");
        }
    }

    public void ensureEquipmentIsAvailable(EquipmentOrder order, LocalDateTime start, LocalDateTime end,
                                           Long excludedReservationId) {
        long reserved = reservationRepository.sumReservedQuantity(
                order.equipment().getId(), start, end, excludedReservationId);
        long available = order.equipment().getTotalQuantity() - reserved;
        if (order.quantity() > available) {
            throw new ConflictException("Equipment '" + order.equipment().getName()
                    + "' is not available in the requested quantity of " + order.quantity()
                    + " at that time (available: " + Math.max(available, 0) + ")");
        }
    }
}
