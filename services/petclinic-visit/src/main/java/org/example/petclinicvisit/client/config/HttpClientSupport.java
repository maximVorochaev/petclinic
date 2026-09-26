package org.example.petclinicvisit.client.config;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/**
 * Utility for creating declarative HTTP-interface clients (e.g. {@link org.example.petclinicvisit.client.VetClient})
 * bound to a base URL and applying request interceptors (e.g. bearer-token propagation)
 * in order. The interceptors are applied in the order they are provided.
 */
@Component
@Slf4j
public class HttpClientSupport {

  /**
   * Builds a declarative HTTP-interface client bound to {@code baseUrl}, applying the given
   * request interceptors (e.g. bearer-token propagation) in order.
   */
  public <T> T create(Class<T> clientType, String baseUrl, RestClient.Builder builder,
      List<ClientHttpRequestInterceptor> interceptors) {
    // ВАЖНО: Добавляем каждый interceptor к builder
    // interceptors.forEach(builder::requestInterceptor); — это добавление interceptor в цепочку обработки RestClient.
    interceptors.forEach(builder::requestInterceptor);

    builder.requestInterceptor((request, body, execution) -> {
      log.debug("HTTP OUT -> {} {}", request.getMethod(), request.getURI());
      log.debug("HTTP OUT headers: {}", request.getHeaders());

      // Выполняем запрос к серверу и получаем ответ
      var response = execution.execute(request, body);

      log.debug("HTTP IN  <- {} {} status={}",
          request.getMethod(), request.getURI(), response.getStatusCode());

      return response;
    });

    RestClient restClient = builder.baseUrl(baseUrl).build();

    var factory = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();

    return factory.createClient(clientType);
  }
}
