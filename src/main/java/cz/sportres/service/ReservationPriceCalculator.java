package cz.sportres.service;

import cz.sportres.domain.EquipmentOrder;
import cz.sportres.domain.Venue;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

/** Reservation price = proportional part of the venue's hourly rate + equipment rental. */
@Component
public class ReservationPriceCalculator {

    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    public BigDecimal calculate(Venue venue, LocalDateTime start, LocalDateTime end, List<EquipmentOrder> orders) {
        BigDecimal minutes = BigDecimal.valueOf(Duration.between(start, end).toMinutes());
        BigDecimal venuePrice = venue.getHourlyPrice().multiply(minutes)
                .divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
        BigDecimal equipmentPrice = orders.stream()
                .map(order -> order.equipment().getRentalPrice().multiply(BigDecimal.valueOf(order.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return venuePrice.add(equipmentPrice).setScale(2, RoundingMode.HALF_UP);
    }
}
