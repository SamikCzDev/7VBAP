package cz.sportres.dto;

import java.math.BigDecimal;

public record EquipmentResponse(Long id, String name, BigDecimal rentalPrice, int totalQuantity) {
}
