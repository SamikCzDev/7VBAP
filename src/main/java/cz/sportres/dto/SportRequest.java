package cz.sportres.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SportRequest(
        @NotBlank(message = "Název je povinný")
        @Size(max = 60, message = "Název může mít nejvýše 60 znaků")
        String name) {
}
