package cz.sportres.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EquipmentRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 80, message = "Name must be at most 80 characters long")
        String name,

        @NotNull(message = "Rental price is required")
        @DecimalMin(value = "0.00", message = "Rental price must not be negative")
        @Digits(integer = 8, fraction = 2, message = "Price may have at most 8 integer and 2 fraction digits")
        BigDecimal rentalPrice,

        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity must not be negative")
        Integer totalQuantity) {
}
