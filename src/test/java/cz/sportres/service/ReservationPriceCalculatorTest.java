package cz.sportres.service;

import static org.assertj.core.api.Assertions.assertThat;

import cz.sportres.domain.Equipment;
import cz.sportres.domain.EquipmentOrder;
import cz.sportres.domain.Venue;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReservationPriceCalculatorTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 5, 10, 10, 0);

    private final ReservationPriceCalculator calculator = new ReservationPriceCalculator();

    @Test
    void chargesHourlyRateForWholeHours() {
        BigDecimal price = calculator.calculate(venue("300.00"), START, START.plusHours(2), List.of());

        assertThat(price).isEqualByComparingTo("600.00");
    }

    @Test
    void chargesProportionallyForPartOfHour() {
        BigDecimal price = calculator.calculate(venue("280.00"), START, START.plusMinutes(90), List.of());

        assertThat(price).isEqualByComparingTo("420.00");
    }

    @Test
    void addsEquipmentRentalPerPiece() {
        List<EquipmentOrder> orders = List.of(
                new EquipmentOrder(new Equipment("Racket", new BigDecimal("60.00"), 10), 2),
                new EquipmentOrder(new Equipment("Ball", new BigDecimal("30.00"), 10), 1));

        BigDecimal price = calculator.calculate(venue("300.00"), START, START.plusHours(1), orders);

        assertThat(price).isEqualByComparingTo("450.00");
    }

    @Test
    void roundsToTwoDecimalPlaces() {
        BigDecimal price = calculator.calculate(venue("100.00"), START, START.plusMinutes(40), List.of());

        assertThat(price).isEqualTo(new BigDecimal("66.67"));
    }

    private static Venue venue(String hourlyPrice) {
        Venue venue = new Venue();
        venue.setHourlyPrice(new BigDecimal(hourlyPrice));
        return venue;
    }
}
