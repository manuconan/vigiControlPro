package com.manuel.vigicontrol.shift.dto;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * Filtros opcionales de GET /shifts y GET /shifts/me.
 * Ejemplo: /shifts?userId=4&status=PROGRAMADO&from=2026-12-01&to=2026-12-31
 */
public record ShiftFilter(
        @Parameter(description = "Usuario asignado (se ignora en /shifts/me)") Long userId,
        @Parameter(description = "Uno o varios estados") List<ShiftStatus> status,
        @Parameter(description = "Zona de la tienda") StoreZone zone,
        @Parameter(description = "Turnos que empiezan desde este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @Parameter(description = "Turnos que empiezan hasta este día (incluido), yyyy-MM-dd")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
) {

    /** Copia del filtro limitada a un usuario concreto */
    public ShiftFilter forUser(Long forcedUserId) {
        return new ShiftFilter(forcedUserId, status, zone, from, to);
    }
}
