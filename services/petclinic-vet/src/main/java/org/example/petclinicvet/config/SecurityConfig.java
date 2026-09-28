package org.example.petclinicvet.config;

import org.example.core.security.KeycloakJwtAuthConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

  /**
   * Local development and tests: no authentication. Active in every environment except
   * {@code docker}/{@code prod}, so {@code mvn test} and IDE runs stay frictionless.
   */
  @Bean
  @Profile("!docker & !prod & !local")
  public SecurityFilterChain openFilterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
    return http.build();
  }

  /**
   * Secured resource server: validates Keycloak JWTs and enforces realm roles. Active in
   * {@code docker}/{@code prod}. Reads are open to any authenticated user (including the
   * {@code SERVICE} account used for machine-to-machine existence checks); writes require
   * {@code VET} or {@code ADMIN}.
   */
  @Bean
  @Profile("docker | prod | local")
  public SecurityFilterChain securedFilterChain(HttpSecurity http) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/v1/vets/**")
                .hasAnyRole("VET", "CLIENT", "INSPECTOR", "ADMIN", "SERVICE")
            .requestMatchers("/api/v1/vets/**").hasAnyRole("VET", "ADMIN")
            .anyRequest().authenticated())
        .oauth2ResourceServer(oauth2 -> oauth2
            .jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakJwtAuthConverter())));
    return http.build();
  }
}
