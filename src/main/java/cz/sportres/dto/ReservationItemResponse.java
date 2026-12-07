package cz.sportres.dto;

import java.math.BigDecimal;

public record ReservationItemResponse(Long equipmentId, String equipmentName, int quantity, BigDecimal rentalPrice) {
}
