package org.example.petclinicvisit.client.interceptor;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Forwards the current end-user's JWT to the downstream service, so the call runs with
 * <em>that user's</em> identity and permissions. Use this instead of client-credentials
 * when the outbound call happens within a user request and the callee should authorize the
 * original user (not the visit service itself).
 */
public class TokenRelayInterceptor implements ClientHttpRequestInterceptor {

  @Override
  public ClientHttpResponse intercept(HttpRequest request, byte[] body,
      ClientHttpRequestExecution execution) throws IOException {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication instanceof JwtAuthenticationToken jwt) {
      request.getHeaders().setBearerAuth(jwt.getToken().getTokenValue());
    }
    return execution.execute(request, body);
  }
}
