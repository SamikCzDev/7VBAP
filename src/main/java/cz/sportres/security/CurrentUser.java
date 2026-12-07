package cz.sportres.security;

import cz.sportres.domain.Role;

/** Přihlášený uživatel tak, jak ho popisuje ověřený JWT. */
public record CurrentUser(Long id, String email, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
