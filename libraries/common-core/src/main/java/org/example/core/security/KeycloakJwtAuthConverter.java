package org.example.core.security;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/**
 * Converts a Keycloak access token into a Spring {@link AbstractAuthenticationToken}.
 *
 * <p>Keycloak puts realm roles under {@code realm_access.roles}; this converter maps each
 * of those to a {@code ROLE_*} authority (so {@code hasRole('VET')} works) while keeping
 * the standard scope-based authorities. Shared across every petclinic resource server so
 * role mapping is defined exactly once.
 */
public class KeycloakJwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {

  private static final String REALM_ACCESS_CLAIM = "realm_access";
  private static final String ROLES_CLAIM = "roles";
  private static final String ROLE_PREFIX = "ROLE_";

  private final JwtGrantedAuthoritiesConverter scopesConverter = new JwtGrantedAuthoritiesConverter();

  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {
    Set<GrantedAuthority> authorities = new HashSet<>(scopesConverter.convert(jwt));
    authorities.addAll(realmRoles(jwt));
    return new JwtAuthenticationToken(jwt, authorities, principalName(jwt));
  }

  private Collection<GrantedAuthority> realmRoles(Jwt jwt) {
    Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS_CLAIM);
    if (realmAccess == null || !(realmAccess.get(ROLES_CLAIM) instanceof List<?> roles)) {
      return Set.of();
    }
    return roles.stream()
        .map(String::valueOf)
        .map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role))
        .collect(Collectors.toSet());
  }

  private String principalName(Jwt jwt) {
    String preferredUsername = jwt.getClaimAsString("preferred_username");
    return preferredUsername != null ? preferredUsername : jwt.getClaimAsString(JwtClaimNames.SUB);
  }
}
