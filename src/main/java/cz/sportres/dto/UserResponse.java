package cz.sportres.dto;

import cz.sportres.domain.Role;

public record UserResponse(Long id, String email, String fullName, Role role) {
}
