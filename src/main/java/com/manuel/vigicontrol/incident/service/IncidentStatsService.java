package com.manuel.vigicontrol.incident.service;

import com.manuel.vigicontrol.incident.dto.IncidentStatsDTO;
import com.manuel.vigicontrol.incident.dto.IncidentStatsDTO.DailyCount;
import com.manuel.vigicontrol.incident.dto.IncidentStatsDTO.ZoneCount;
import com.manuel.vigicontrol.incident.enums.IncidentPriority;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cifras para el panel. Todo se calcula con consultas agregadas (GROUP BY)
 * en la base de datos: no se cargan las incidencias en memoria.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IncidentStatsService {

    public static final int DEFAULT_DAYS = 14;
    public static final int MAX_DAYS = 90;
    private static final List<IncidentStatus> ACTIVE = List.of(IncidentStatus.ABIERTA, IncidentStatus.EN_CURSO);

    private final IncidentRepository incidentRepository;
    private final Clock clock = Clock.systemDefaultZone();

    public IncidentStatsDTO getStats(int requestedDays) {
        int days = Math.clamp(requestedDays, 1, MAX_DAYS);
        LocalDate today = LocalDate.now(clock);
        LocalDateTime windowStart = today.minusDays(days - 1L).atStartOfDay();

        Map<IncidentStatus, Long> byStatus = new EnumMap<>(IncidentStatus.class);
        for (IncidentStatus s : IncidentStatus.values()) byStatus.put(s, 0L);
        incidentRepository.countGroupedByStatus().forEach(row -> byStatus.put((IncidentStatus) row[0], (Long) row[1]));

        Map<IncidentPriority, Long> activeByPriority = new EnumMap<>(IncidentPriority.class);
        for (IncidentPriority p : IncidentPriority.values()) activeByPriority.put(p, 0L);
        incidentRepository.countGroupedByPriority(ACTIVE)
                .forEach(row -> activeByPriority.put((IncidentPriority) row[0], (Long) row[1]));

        List<ZoneCount> byZone = incidentRepository.countGroupedByZoneSince(windowStart).stream()
                .map(row -> new ZoneCount((StoreZone) row[0], (Long) row[1]))
                .toList();

        // Rellena los días sin incidencias para que la gráfica no tenga huecos
        Map<LocalDate, Long> perDay = new HashMap<>();
        incidentRepository.countGroupedByDaySince(windowStart)
                .forEach(row -> perDay.put((LocalDate) row[0], (Long) row[1]));
        List<DailyCount> daily = windowStart.toLocalDate().datesUntil(today.plusDays(1))
                .map(d -> new DailyCount(d, perDay.getOrDefault(d, 0L)))
                .toList();

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long active = ACTIVE.stream().mapToLong(byStatus::get).sum();

        return new IncidentStatsDTO(
                total,
                active,
                activeByPriority.get(IncidentPriority.CRITICA),
                perDay.getOrDefault(today, 0L),
                byStatus,
                activeByPriority,
                byZone,
                daily,
                days);
    }
}
