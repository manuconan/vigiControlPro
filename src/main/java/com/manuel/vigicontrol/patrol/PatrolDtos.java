package com.manuel.vigicontrol.patrol;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PatrolDtos {

    private PatrolDtos() {
    }

    public record PointRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100, message = "Máximo 100 caracteres") String name,
            @NotNull(message = "La zona es obligatoria") StoreZone zone,
            @Size(max = 255, message = "Máximo 255 caracteres") String instructions,
            @Min(value = 0, message = "El orden no puede ser negativo")
            @Max(value = 9999, message = "Orden demasiado alto") int position,
            boolean active
    ) {
    }

    public record PointResponse(Long id, String name, StoreZone zone, String instructions, int position, boolean active) {
    }

    public record CheckRequest(
            @NotNull(message = "Indica el punto") Long pointId,
            boolean ok,
            @Size(max = 255, message = "Máximo 255 caracteres") String notes
    ) {
    }

    public record FinishRequest(@Size(max = 500, message = "Máximo 500 caracteres") String notes) {
    }

    /** Punto dentro de una ronda, revisado o no */
    public record PatrolPoint(
            Long pointId,
            String name,
            StoreZone zone,
            String instructions,
            boolean checked,
            Boolean ok,
            LocalDateTime checkedAt,
            String notes
    ) {
    }

    public record PatrolResponse(
            Long id,
            String username,
            LocalDateTime startedAt,
            LocalDateTime finishedAt,
            PatrolEntity.Status status,
            String notes,
            long checkedPoints,
            long anomalies,
            /** Solo en el detalle (GET /patrols/{id}); en los listados es null */
            List<PatrolPoint> points
    ) {
    }

    public record PatrolFilter(
            Long userId,
            List<PatrolEntity.Status> status,
            Boolean withAnomalies,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
    }
}
