package cz.sportres.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReservationItemRequest(
        @NotNull(message = "Id vybavení je povinné")
        Long equipmentId,

        @NotNull(message = "Počet kusů je povinný")
        @Min(value = 1, message = "Počet kusů musí být alespoň 1")
        Integer quantity) {
}
