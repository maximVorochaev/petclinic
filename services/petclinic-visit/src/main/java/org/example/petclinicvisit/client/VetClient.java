package org.example.petclinicvisit.client;

import org.example.petclinicvisit.client.dto.VetResponseDto;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange(url = "/api/v1/vets")
public interface VetClient {

  @GetExchange("/{vetId}")

  //Use exponential backoff for production (waits longer between retries):
  //The delay parameter is in milliseconds. Start with 100-500 ms for testing, adjust based on your service's typical recovery time.
  @Retryable(retryFor =
      {
          ResourceAccessException.class,
          HttpServerErrorException.class,
          HttpClientErrorException.class
      }, maxAttempts = 3, backoff = @Backoff(delay = 200, multiplier = 2))
  VetResponseDto getVetById(@PathVariable Long vetId);
}
