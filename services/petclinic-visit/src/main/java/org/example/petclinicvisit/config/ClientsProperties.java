package org.example.petclinicvisit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Base URLs of the downstream services this service calls. Bound from {@code clients.*}
 * (e.g. {@code clients.vet.base-url} / env {@code CLIENTS_VET_BASE_URL}) so endpoints change
 * per environment without recompiling.
 */
@ConfigurationProperties(prefix = "clients")
public record ClientsProperties(Vet vet) {

  public ClientsProperties {
    if (vet == null) {
      vet = new Vet(null);
    }
  }

  public record Vet(String baseUrl) {
    public Vet {
      if (baseUrl == null || baseUrl.isBlank()) {
        baseUrl = "http://localhost:8081";
      }
    }
  }
}
