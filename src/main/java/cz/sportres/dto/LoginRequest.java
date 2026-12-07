package cz.sportres.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "E-mail je povinný") String email,
        @NotBlank(message = "Heslo je povinné") String password) {
}
