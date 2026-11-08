package com.webstore.security;

import com.webstore.domain.Role;
import com.webstore.exception.ApiException;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Reads the logged-in user from the JWT in the security context. */
@Component
public class CurrentUser {

    public Optional<Jwt> jwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            return Optional.of(token.getToken());
        }
        return Optional.empty();
    }

    public Long id() {
        Jwt jwt = jwt().orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        Object claim = jwt.getClaim(JwtService.USER_ID_CLAIM);
        if (claim instanceof Number number) {
            return number.longValue();
        }
        throw ApiException.unauthorized("Invalid token");
    }

    public String username() {
        return jwt().map(Jwt::getSubject).orElse("anonymous");
    }

    public boolean hasAnyRole(String... roles) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> Arrays.stream(roles).anyMatch(role -> authority.equals("ROLE_" + role)));
    }

    public boolean isStaff() {
        return hasAnyRole(Role.ADMIN, Role.ADVANCED_USER, Role.SIMPLE_USER);
    }

    public boolean canManageOrders() {
        return hasAnyRole(Role.ADMIN, Role.ADVANCED_USER);
    }
}
