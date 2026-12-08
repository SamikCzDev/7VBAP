package cz.sportres.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import cz.sportres.domain.Equipment;
import cz.sportres.domain.EquipmentOrder;
import cz.sportres.domain.Venue;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.InvalidRequestException;
import cz.sportres.repository.ReservationRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationValidatorTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Prague");
    private static final LocalDateTime NOW = LocalDateTime.of(2030, 5, 10, 12, 0);
    private static final LocalDateTime TOMORROW_10 = LocalDateTime.of(2030, 5, 11, 10, 0);

    @Mock
    private ReservationRepository reservationRepository;

    private ReservationValidator validator;
    private Venue venue;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        validator = new ReservationValidator(reservationRepository, clock);
        venue = new Venue();
        venue.setOpeningHours(LocalTime.of(8, 0), LocalTime.of(20, 0));
    }

    @Test
    void acceptsReservationInsideOpeningHours() {
        assertThatCode(() -> validator.validateTimeRange(venue, TOMORROW_10, TOMORROW_10.plusHours(1)))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsReservationTouchingOpeningAndClosingTime() {
        LocalDateTime opening = LocalDateTime.of(2030, 5, 11, 8, 0);

        assertThatCode(() -> validator.validateTimeRange(venue, opening, opening.plusHours(12)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsEndBeforeStart() {
        assertInvalid(TOMORROW_10, TOMORROW_10.minusHours(1), "endTime");
    }

    @Test
    void rejectsStartInThePast() {
        assertInvalid(NOW.minusHours(1), NOW.plusHours(1), "startTime");
    }

    @Test
    void rejectsReservationSpanningTwoDays() {
        assertInvalid(TOMORROW_10, TOMORROW_10.plusDays(1), "endTime");
    }

    @Test
    void rejectsReservationShorterThanMinimum() {
        assertInvalid(TOMORROW_10, TOMORROW_10.plusMinutes(15), "endTime");
    }

    @Test
    void rejectsReservationOutsideOpeningHours() {
        LocalDateTime beforeOpening = LocalDateTime.of(2030, 5, 11, 7, 0);
        LocalDateTime evening = LocalDateTime.of(2030, 5, 11, 19, 30);

        assertInvalid(beforeOpening, beforeOpening.plusHours(2), "startTime");
        assertInvalid(evening, evening.plusHours(1), "startTime");
    }

    @Test
    void rejectsOverlappingReservation() {
        when(reservationRepository.existsOverlapping(any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> validator.ensureVenueIsFree(venue, TOMORROW_10, TOMORROW_10.plusHours(1), null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void acceptsEquipmentWhenEnoughPiecesRemain() {
        EquipmentOrder order = new EquipmentOrder(new Equipment("Racket", BigDecimal.TEN, 5), 2);
        when(reservationRepository.sumReservedQuantity(any(), any(), any(), eq(null))).thenReturn(3L);

        assertThatCode(() -> validator.ensureEquipmentIsAvailable(
                order, TOMORROW_10, TOMORROW_10.plusHours(1), null)).doesNotThrowAnyException();
    }

    @Test
    void rejectsEquipmentWhenNotEnoughPiecesRemain() {
        EquipmentOrder order = new EquipmentOrder(new Equipment("Racket", BigDecimal.TEN, 5), 3);
        when(reservationRepository.sumReservedQuantity(any(), any(), any(), eq(null))).thenReturn(3L);

        assertThatThrownBy(() -> validator.ensureEquipmentIsAvailable(
                order, TOMORROW_10, TOMORROW_10.plusHours(1), null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("available: 2");
    }

    private void assertInvalid(LocalDateTime start, LocalDateTime end, String expectedField) {
        assertThatThrownBy(() -> validator.validateTimeRange(venue, start, end))
                .isInstanceOf(InvalidRequestException.class)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo(expectedField);
    }
}
