package org.example.petclinicvisit.dto.response;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Data;
import org.example.petclinicvisit.model.VisitStatusEnum;

public record VisitResponseDto(
    Long id,
    @NotNull(message = "Vet should be specified")
    Long vetId,
    @NotNull(message = "Pet should be specified")
    Long petId,
    LocalDateTime scheduledAt,
    @Size(max = 1000, message = "Too long reason")
    String reason,
    VisitStatusEnum status
) {

}
