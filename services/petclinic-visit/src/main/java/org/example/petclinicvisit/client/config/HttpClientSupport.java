package org.example.petclinicvisit.client.config;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Component
@Slf4j
public class HttpClientSupport {

  /**
   * Builds a declarative HTTP-interface client bound to {@code baseUrl}, applying the given
   * request interceptors (e.g. bearer-token propagation) in order.
   */
  public <T> T create(Class<T> clientType, String baseUrl, RestClient.Builder builder,
      List<ClientHttpRequestInterceptor> interceptors) {
    interceptors.forEach(builder::requestInterceptor);
    RestClient restClient = builder.baseUrl(baseUrl).build();

    var factory = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();

    return factory.createClient(clientType);
  }
}
