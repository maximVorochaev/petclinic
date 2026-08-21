package org.example.petclinicvet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PetclinicVetApplicationTests {

  @Test
  void contextLoads() {
  }

}
