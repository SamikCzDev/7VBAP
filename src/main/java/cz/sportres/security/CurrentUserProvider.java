package cz.sportres.security;

import cz.sportres.domain.Role;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Zpřístupňuje přihlášeného uživatele aplikační vrstvě bez závislosti na formátu tokenu. */
@Component
public class CurrentUserProvider {

    public CurrentUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AuthenticationCredentialsNotFoundException("Chybí přihlášený uživatel");
        }
        Number userId = jwt.getClaim(JwtTokenService.USER_ID_CLAIM);
        Role role = Role.valueOf(jwt.getClaimAsString(JwtTokenService.ROLE_CLAIM));
        return new CurrentUser(userId.longValue(), jwt.getSubject(), role);
    }
}
