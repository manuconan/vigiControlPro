package com.manuel.vigicontrol.incident.dto;

import com.manuel.vigicontrol.incident.enums.IncidentPriority;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.incident.enums.IncidentType;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * Filtros opcionales de GET /incidents (query params). Todos se combinan con AND.
 * Ejemplo: /incidents?status=ABIERTA&status=EN_CURSO&priority=CRITICA&zone=CAJAS&from=2026-01-01
 */
public record IncidentFilter(
        @Parameter(description = "Uno o varios estados") List<IncidentStatus> status,
        @Parameter(description = "Una o varias prioridades") List<IncidentPriority> priority,
        @Parameter(description = "Tipo de incidencia") IncidentType type,
        @Parameter(description = "Zona de la tienda") StoreZone zone,
        @Parameter(description = "Usuario que la registró (exacto)") String reportedBy,
        @Parameter(description = "Texto contenido en la descripción") String q,
        @Parameter(description = "Creadas desde este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @Parameter(description = "Creadas hasta este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
) {
}
