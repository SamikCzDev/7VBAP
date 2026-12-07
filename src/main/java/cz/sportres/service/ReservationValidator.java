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

/** Obchodní pravidla, která musí splnit každá nová i upravovaná rezervace. */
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
            throw new InvalidRequestException("endTime", "Konec rezervace musí být po jejím začátku");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidRequestException("startTime", "Rezervace musí začínat v budoucnosti");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new InvalidRequestException("endTime", "Rezervace musí začínat i končit ve stejný den");
        }
        if (Duration.between(start, end).compareTo(MIN_DURATION) < 0) {
            throw new InvalidRequestException("endTime",
                    "Rezervace musí trvat alespoň " + MIN_DURATION.toMinutes() + " minut");
        }
        if (start.toLocalTime().isBefore(venue.getOpensAt()) || end.toLocalTime().isAfter(venue.getClosesAt())) {
            throw new InvalidRequestException("startTime", "Rezervace musí být v otevírací době "
                    + venue.getOpensAt() + "–" + venue.getClosesAt());
        }
    }

    /**
     * @param excludedReservationId upravovaná rezervace, která se do kolizí nepočítá; u nové {@code null}
     */
    public void ensureVenueIsFree(Venue venue, LocalDateTime start, LocalDateTime end,
                                  Long excludedReservationId) {
        if (reservationRepository.existsOverlapping(venue.getId(), start, end, excludedReservationId)) {
            throw new ConflictException("Sportoviště je v požadovaném čase již obsazené");
        }
    }

    public void ensureEquipmentIsAvailable(EquipmentOrder order, LocalDateTime start, LocalDateTime end,
                                           Long excludedReservationId) {
        long reserved = reservationRepository.sumReservedQuantity(
                order.equipment().getId(), start, end, excludedReservationId);
        long available = order.equipment().getTotalQuantity() - reserved;
        if (order.quantity() > available) {
            throw new ConflictException("Vybavení '" + order.equipment().getName()
                    + "' není v požadovaném čase dostupné v počtu " + order.quantity()
                    + " ks (volných: " + Math.max(available, 0) + ")");
        }
    }
}
