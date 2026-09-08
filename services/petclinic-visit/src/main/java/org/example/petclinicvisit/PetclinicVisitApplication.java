package org.example.petclinicvisit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

@SpringBootApplication
@EnableRetry
public class PetclinicVisitApplication {

  public static void main(String[] args) {
    SpringApplication.run(PetclinicVisitApplication.class, args);
  }
}
