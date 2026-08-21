package org.example.petclinicvisit.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.experimental.Accessors;
import org.example.petclinicvisit.model.VisitStatusEnum;

@Accessors(chain = true)
public record VisitRequestDto(
    Long id,
    @NotNull(message = "Vet should be specified")
    Long vetId,
    @NotNull(message = "Pet should be specified")
    Long petId,
    LocalDateTime scheduledAt,
    @Size(max = 1000, message = "Too long reason")
    String reason,
    VisitStatusEnum status
) {}
