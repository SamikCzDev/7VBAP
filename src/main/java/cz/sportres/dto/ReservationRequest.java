package cz.sportres.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationRequest(
        @NotNull(message = "Sportoviště je povinné")
        Long venueId,

        @NotNull(message = "Začátek je povinný")
        LocalDateTime startTime,

        @NotNull(message = "Konec je povinný")
        LocalDateTime endTime,

        @Size(max = 500, message = "Poznámka může mít nejvýše 500 znaků")
        String note,

        List<@NotNull(message = "Položka vybavení nesmí být prázdná") @Valid ReservationItemRequest> equipment) {

    /** Vybavení je nepovinné; chybějící seznam znamená rezervaci bez vybavení. */
    public ReservationRequest {
        equipment = equipment == null ? List.of() : equipment;
    }
}
