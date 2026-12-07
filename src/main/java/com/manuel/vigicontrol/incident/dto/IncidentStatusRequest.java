package com.manuel.vigicontrol.incident.dto;

import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de PATCH /incidents/{id}/status  ->  {"status": "EN_CURSO"}
 */
public record IncidentStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        IncidentStatus status
) {
}
