package cz.sportres.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "E-mail je povinný")
        @Email(message = "E-mail nemá platný formát")
        @Size(max = 255, message = "E-mail může mít nejvýše 255 znaků")
        String email,

        @NotBlank(message = "Heslo je povinné")
        @Size(min = 8, max = 72, message = "Heslo musí mít 8 až 72 znaků")
        String password,

        @NotBlank(message = "Jméno je povinné")
        @Size(max = 100, message = "Jméno může mít nejvýše 100 znaků")
        String fullName) {
}
