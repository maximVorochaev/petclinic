package org.example.petclinicvet.dto.response;

import java.time.LocalDateTime;

public record VetResponse(
    Long id,
    String firstName,
    String lastName,
    String specialty,
    String email,
    String phoneNumber,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
}

