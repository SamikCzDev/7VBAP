package cz.sportres.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EquipmentRequest(
        @NotBlank(message = "Název je povinný")
        @Size(max = 80, message = "Název může mít nejvýše 80 znaků")
        String name,

        @NotNull(message = "Cena půjčení je povinná")
        @DecimalMin(value = "0.00", message = "Cena půjčení nesmí být záporná")
        @Digits(integer = 8, fraction = 2, message = "Cena může mít nejvýše 8 celých a 2 desetinná místa")
        BigDecimal rentalPrice,

        @NotNull(message = "Počet kusů je povinný")
        @Min(value = 0, message = "Počet kusů nesmí být záporný")
        Integer totalQuantity) {
}
