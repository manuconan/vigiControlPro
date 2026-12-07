package com.manuel.vigicontrol.intervention.dto;

import com.manuel.vigicontrol.intervention.enums.InterventionStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de PATCH /interventions/{id}/status  ->  {"status": "FINALIZADA"}
 */
public record InterventionStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        InterventionStatus status
) {
}
