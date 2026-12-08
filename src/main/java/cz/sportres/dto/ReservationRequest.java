package cz.sportres.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationRequest(
        @NotNull(message = "Venue is required")
        Long venueId,

        @NotNull(message = "Start time is required")
        LocalDateTime startTime,

        @NotNull(message = "End time is required")
        LocalDateTime endTime,

        @Size(max = 500, message = "Note must be at most 500 characters long")
        String note,

        List<@NotNull(message = "Equipment item must not be null") @Valid ReservationItemRequest> equipment) {

    /** Equipment is optional; a missing list means a reservation without equipment. */
    public ReservationRequest {
        equipment = equipment == null ? List.of() : equipment;
    }
}
