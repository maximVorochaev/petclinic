package org.example.petclinicvet.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateVetRequest(
    @NotBlank(message = "firstName is required")
    @Size(max = 100, message = "firstName must be <= 100 chars")
    String firstName,

    @NotBlank(message = "lastName is required")
    @Size(max = 100, message = "lastName must be <= 100 chars")
    String lastName,

    @NotBlank(message = "specialty is required")
    @Size(max = 100, message = "specialty must be <= 100 chars")
    String specialty,

    @NotBlank(message = "email is required")
    @Email(message = "email must be valid")
    @Size(max = 255, message = "email must be <= 255 chars")
    String email,

    @NotBlank(message = "phoneNumber is required")
    @Size(max = 30, message = "phoneNumber must be <= 30 chars")
    String phoneNumber
) {
}

