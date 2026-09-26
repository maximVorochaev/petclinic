package org.example.petclinicvisit.config;

import java.util.ArrayList;
import java.util.List;
import org.example.petclinicvisit.client.VetClient;
import org.example.petclinicvisit.client.config.HttpClientSupport;
import org.example.petclinicvisit.client.interceptor.OAuth2ClientCredentialsInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

/**
 * Configures a {@link VetClient} for calling the vet service. Uses an OAuth2 client-credentials
 * interceptor to attach a machine-to-machine bearer token to outbound requests. The token is
 * obtained and cached/refreshed by the {@link OAuth2AuthorizedClientManager} for the given client registration.
 */
@Configuration
@EnableConfigurationProperties(ClientsProperties.class)
public class VetClientConfig {

  /** Must match the {@code spring.security.oauth2.client.registration.<id>} used for vet. */
  private static final String VET_REGISTRATION_ID = "vet";

  @Bean
  public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  /**
   * Client-credentials manager for machine-to-machine tokens. Uses the service-based
   * manager (no HTTP request context required). Present only when an OAuth2 client
   * registration is configured (docker/prod); absent in local dev, where calls go
   * unauthenticated against the open profile.
   */
  @Bean
  @ConditionalOnBean(ClientRegistrationRepository.class)
  public OAuth2AuthorizedClientManager authorizedClientManager(
      ClientRegistrationRepository clientRegistrationRepository,
      OAuth2AuthorizedClientService authorizedClientService) {
    var provider = OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build();
    var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
        clientRegistrationRepository, authorizedClientService);
    manager.setAuthorizedClientProvider(provider);
    return manager;
  }

  /**
   * Creates a {@link VetClient} for calling the vet service.
   * Attaches an OAuth2 client-credentials interceptor to outbound requests,
   * which obtains a machine-to-machine bearer token from the {@link OAuth2AuthorizedClientManager}
   * the given client registration.
   *
   * @param httpClientSupport
   * @param builder
   * @param properties
   * @param authorizedClientManager
   * @return
   */
  @Bean
  public VetClient vetClient(HttpClientSupport httpClientSupport, RestClient.Builder builder,
      ClientsProperties properties,
      ObjectProvider<OAuth2AuthorizedClientManager> authorizedClientManager) {
    List<ClientHttpRequestInterceptor> interceptors = new ArrayList<>();
    // проверяем, доступен ли OAuth2AuthorizedClientManager
    OAuth2AuthorizedClientManager manager = authorizedClientManager.getIfAvailable();
    // если доступен (т.е. docker профиль с OAuth2 включен), добавляем interceptor
    if (manager != null) {
      // Default S2S: attach a machine bearer token. For calls that must run as the
      // end user, swap in TokenRelayInterceptor instead.
      interceptors.add(new OAuth2ClientCredentialsInterceptor(manager, VET_REGISTRATION_ID));
    }
    return httpClientSupport.create(VetClient.class, properties.vet().baseUrl(), builder,
        interceptors);
  }
}
