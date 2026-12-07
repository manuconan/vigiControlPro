package com.manuel.vigicontrol.incident.dto;

import com.manuel.vigicontrol.incident.enums.IncidentPriority;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.shared.enums.StoreZone;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Resumen para el panel de control.
 *
 * @param total            incidencias registradas en total
 * @param active           ABIERTA + EN_CURSO
 * @param criticalActive   activas con prioridad CRITICA
 * @param today            registradas hoy
 * @param byStatus         total por estado (todos los estados, aunque sea 0)
 * @param activeByPriority activas por prioridad (todas las prioridades, aunque sea 0)
 * @param byZone           zonas con incidencias en los últimos {@code days} días, de más a menos
 * @param daily            incidencias por día en los últimos {@code days} días (incluye días con 0)
 * @param days             tamaño de la ventana usada en byZone y daily
 */
public record IncidentStatsDTO(
        long total,
        long active,
        long criticalActive,
        long today,
        Map<IncidentStatus, Long> byStatus,
        Map<IncidentPriority, Long> activeByPriority,
        List<ZoneCount> byZone,
        List<DailyCount> daily,
        int days
) {
    public record ZoneCount(StoreZone zone, long count) {
    }

    public record DailyCount(LocalDate date, long count) {
    }
}
