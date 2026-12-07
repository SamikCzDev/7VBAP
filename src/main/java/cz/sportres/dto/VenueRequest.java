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
        @NotBlank(message = "Název je povinný")
        @Size(max = 120, message = "Název může mít nejvýše 120 znaků")
        String name,

        @NotBlank(message = "Adresa je povinná")
        @Size(max = 200, message = "Adresa může mít nejvýše 200 znaků")
        String address,

        @NotBlank(message = "Město je povinné")
        @Size(max = 80, message = "Město může mít nejvýše 80 znaků")
        String city,

        @NotNull(message = "Povrch je povinný")
        SurfaceType surface,

        @NotNull(message = "Údaj, zda je sportoviště kryté, je povinný")
        Boolean indoor,

        @NotNull(message = "Kapacita je povinná")
        @Min(value = 1, message = "Kapacita musí být alespoň 1")
        Integer capacity,

        @NotNull(message = "Cena za hodinu je povinná")
        @DecimalMin(value = "0.00", message = "Cena za hodinu nesmí být záporná")
        @Digits(integer = 8, fraction = 2, message = "Cena může mít nejvýše 8 celých a 2 desetinná místa")
        BigDecimal hourlyPrice,

        @NotNull(message = "Začátek otevírací doby je povinný")
        LocalTime opensAt,

        @NotNull(message = "Konec otevírací doby je povinný")
        LocalTime closesAt,

        @NotEmpty(message = "Sportoviště musí mít alespoň jeden sport")
        Set<@NotNull(message = "Id sportu nesmí být prázdné") Long> sportIds) {
}
