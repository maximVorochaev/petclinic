package org.example.petclinicvisit.client.interceptor;

import java.io.IOException;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;

/**
 * Attaches a machine-to-machine bearer token (OAuth2 client-credentials grant) to outbound
 * requests. The token is obtained and cached/refreshed by the {@link OAuth2AuthorizedClientManager}
 * for the given client registration.
 */
@Slf4j
public class OAuth2ClientCredentialsInterceptor implements ClientHttpRequestInterceptor {

  private final OAuth2AuthorizedClientManager authorizedClientManager;
  private final String clientRegistrationId;

  public OAuth2ClientCredentialsInterceptor(OAuth2AuthorizedClientManager authorizedClientManager,
      String clientRegistrationId) {
    this.authorizedClientManager = authorizedClientManager;
    this.clientRegistrationId = clientRegistrationId;
  }

  @Override
  public ClientHttpResponse intercept(HttpRequest request, byte[] body,
      ClientHttpRequestExecution execution) throws IOException {
    log.debug("B2B authorize start: registrationId={}, method={}, uri={}",
        clientRegistrationId, request.getMethod(), request.getURI());

    // Build an authorization request so the manager can resolve, cache, or refresh
    // the client-credentials access token.
    OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
        .withClientRegistrationId(clientRegistrationId)
        .principal(clientRegistrationId)
        .build();
    // Запрос токена у OAuth2AuthorizedClientManager
    OAuth2AuthorizedClient client = authorizedClientManager.authorize(authorizeRequest);

    // 3. Если токен получен, добавляем в заголовок
    if (client != null) {
      Instant expiresAt = client.getAccessToken().getExpiresAt();
      String tokenValue = client.getAccessToken().getTokenValue();
      String tokenPreview = tokenValue == null || tokenValue.length() < 20
          ? "<empty>"
          : tokenValue.substring(0, 20) + "...";

      log.debug("B2B token acquired: registrationId={}, tokenType={}, expiresAt={}, tokenPreview={}",
          clientRegistrationId,
          client.getAccessToken().getTokenType().getValue(),
          expiresAt,
          tokenPreview);

      request.getHeaders().setBearerAuth(tokenValue);
    }
    log.debug("B2B outbound request headers: AuthorizationPresent={}, uri={}",
        request.getHeaders().containsHeader("Authorization"),
        request.getURI());

    // Execute the outbound request after the bearer token has been added.
    ClientHttpResponse response = execution.execute(request, body);

    log.debug("B2B outbound response: status={} uri={}",
        response.getStatusCode(), request.getURI());

    return response;
  }
}
