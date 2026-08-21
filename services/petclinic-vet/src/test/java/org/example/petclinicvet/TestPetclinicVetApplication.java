package org.example.petclinicvet;

import org.springframework.boot.SpringApplication;

public class TestPetclinicVetApplication {

  public static void main(String[] args) {
    SpringApplication.from(PetclinicVetApplication::main).with(TestcontainersConfiguration.class)
        .run(args);
  }
}
