package cz.sportres.dto;

import cz.sportres.domain.SurfaceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Set;

public record VenueRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must be at most 120 characters long")
        String name,

        @NotBlank(message = "Address is required")
        @Size(max = 200, message = "Address must be at most 200 characters long")
        String address,

        @NotBlank(message = "City is required")
        @Size(max = 80, message = "City must be at most 80 characters long")
        String city,

        @NotNull(message = "Surface is required")
        SurfaceType surface,

        @NotNull(message = "Indoor flag is required")
        Boolean indoor,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        Integer capacity,

        @NotNull(message = "Hourly price is required")
        @DecimalMin(value = "0.00", message = "Hourly price must not be negative")
        @Digits(integer = 8, fraction = 2, message = "Price may have at most 8 integer and 2 fraction digits")
        BigDecimal hourlyPrice,

        @NotNull(message = "Opening time is required")
        LocalTime opensAt,

        @NotNull(message = "Closing time is required")
        LocalTime closesAt,

        @NotEmpty(message = "Venue must have at least one sport")
        Set<@NotNull(message = "Sport id must not be null") Long> sportIds,

        Set<@NotNull(message = "Equipment id must not be null") Long> equipmentIds) {

    /** Equipment is optional; a missing list means the venue offers none. */
    public VenueRequest {
        equipmentIds = equipmentIds == null ? Set.of() : equipmentIds;
    }
}
