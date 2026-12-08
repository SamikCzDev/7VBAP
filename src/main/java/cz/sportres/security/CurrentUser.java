package cz.sportres.security;

import cz.sportres.domain.Role;

/** The authenticated user as described by the verified JWT. */
public record CurrentUser(Long id, String email, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
