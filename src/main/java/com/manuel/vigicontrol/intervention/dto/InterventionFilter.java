package com.manuel.vigicontrol.intervention.dto;

import com.manuel.vigicontrol.intervention.enums.InterventionStatus;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * Filtros opcionales de GET /interventions.
 * Ejemplo: /interventions?incidentId=5&status=ABIERTA&status=EN_CURSO
 */
public record InterventionFilter(
        @Parameter(description = "Incidencia a la que pertenece") Long incidentId,
        @Parameter(description = "Uno o varios estados") List<InterventionStatus> status,
        @Parameter(description = "Usuario que la realizó (exacto)") String username,
        @Parameter(description = "Texto contenido en la descripción") String q,
        @Parameter(description = "Creadas desde este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @Parameter(description = "Creadas hasta este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
) {
}
