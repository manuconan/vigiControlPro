package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.theft.TheftDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.manuel.vigicontrol.theft.TheftEnums.StoreSection;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.manuel.vigicontrol.common.QueryUtils.*;

@Service
@RequiredArgsConstructor
@Transactional
public class TheftService {

    private static final Set<String> SORT = Set.of("id", "occurredAt", "zone", "recoveredValue", "lostValue");

    private final TheftRepository repository;
    private final PackagingFindRepository findRepository;
    private final IncidentRepository incidentRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<TheftResponse> search(TheftFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toResponse);
    }

    @Transactional(readOnly = true)
    public TheftResponse get(Long id) {
        return toResponse(find(id));
    }

    public TheftResponse create(TheftRequest request) {
        TheftEntity theft = new TheftEntity();
        apply(theft, request);
        theft.setRegisteredBy(currentUserProvider.getCurrentUser());
        repository.save(theft);
        return toResponse(theft);
    }

    public TheftResponse update(Long id, TheftRequest request) {
        TheftEntity theft = find(id);
        apply(theft, request);
        repository.save(theft);
        return toResponse(theft);
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    /** Resumen de los últimos días (1-365) */
    @Transactional(readOnly = true)
    public TheftStats stats(Integer days) {
        int window = days == null ? 30 : Math.max(1, Math.min(days, 365));
        var since = LocalDate.now().minusDays(window - 1L).atStartOfDay();
        Object[] totals = repository.totalsSince(since).get(0);
        List<ZoneTotal> zones = repository.byZoneSince(since).stream()
                .map(r -> new ZoneTotal((StoreZone) r[0], ((Number) r[1]).longValue(), toDecimal(r[2])))
                .toList();
        return new TheftStats(window, ((Number) totals[0]).longValue(), ((Number) totals[1]).longValue(),
                toDecimal(totals[2]), toDecimal(totals[3]), zones);
    }

    private static BigDecimal toDecimal(Object value) {
        return value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
    }

    private Specification<TheftEntity> spec(TheftFilter f) {
        List<Specification<TheftEntity>> specs = new ArrayList<>();
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (f.section() != null && !f.section().isEmpty()) {
            specs.add((root, query, cb) -> root.get("section").in(f.section()));
        }
        if (f.detained() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("detained"), f.detained()));
        }
        if (f.policeNotified() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("policeNotified"), f.policeNotified()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "products", "suspectDescription", "complaintNumber", "notes"));
        }
        specs.addAll(dayRange("occurredAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private void apply(TheftEntity t, TheftRequest r) {
        t.setOccurredAt(r.occurredAt());
        t.setZone(r.zone());
        t.setProducts(r.products().trim());
        t.setRecoveredValue(r.recoveredValue());
        t.setLostValue(r.lostValue());
        t.setDetained(r.detained());
        t.setPoliceNotified(r.policeNotified());
        t.setComplaintNumber(trimToNull(r.complaintNumber()));
        t.setSuspectDescription(trimToNull(r.suspectDescription()));
        t.setNotes(trimToNull(r.notes()));
        t.setSection(r.section());
        t.setSuspectSex(r.suspectSex());
        t.setSuspectAge(r.suspectAge());
        t.setSuspectsCount(r.suspectsCount());
        t.setMethod(r.method());
        t.setRepeatOffender(r.repeatOffender());
        t.setIncident(r.incidentId() == null ? null : incidentRepository.findById(r.incidentId())
                .orElseThrow(() -> new NotFoundException("La incidencia #" + r.incidentId() + " no existe")));
    }

    private TheftResponse toResponse(TheftEntity t) {
        return new TheftResponse(t.getId(), t.getOccurredAt(), t.getZone(), t.getProducts(), t.getRecoveredValue(),
                t.getLostValue(), t.isDetained(), t.isPoliceNotified(), t.getComplaintNumber(),
                t.getSuspectDescription(), t.getIncident() == null ? null : t.getIncident().getId(),
                t.getRegisteredBy().getUsername(), t.getNotes(), t.getCreatedAt(), t.getSection(), t.getSuspectSex(),
                t.getSuspectAge(), t.getSuspectsCount(), t.getMethod(), t.isRepeatOffender());
    }

    // ------------------------------------------------------------------ Análisis

    /**
     * Análisis de los últimos días (1-365): secciones, sitios donde aparecen envoltorios,
     * perfil objetivo del autor, horas y días de la semana.
     * Se agrega en memoria: el volumen de una tienda (cientos al año) no justifica una consulta por gráfica.
     */
    @Transactional(readOnly = true)
    public TheftAnalysis analysis(Integer days) {
        int window = days == null ? 90 : Math.max(1, Math.min(days, 365));
        LocalDateTime since = LocalDate.now().minusDays(window - 1L).atStartOfDay();
        List<TheftEntity> thefts = repository.findByOccurredAtGreaterThanEqual(since);
        List<PackagingFindEntity> finds = findRepository.findByFoundAtGreaterThanEqual(since);

        // Secciones: hurtos vistos + envoltorios encontrados
        Map<StoreSection, long[]> sectionCounts = new EnumMap<>(StoreSection.class);
        Map<StoreSection, BigDecimal[]> sectionValues = new EnumMap<>(StoreSection.class);
        for (TheftEntity t : thefts) {
            if (t.getSection() == null) continue;
            sectionCounts.computeIfAbsent(t.getSection(), s -> new long[3])[0]++;
            BigDecimal[] v = sectionValues.computeIfAbsent(t.getSection(), s -> zeros());
            v[0] = v[0].add(t.getRecoveredValue()).add(t.getLostValue());
        }
        for (PackagingFindEntity f : finds) {
            long[] c = sectionCounts.computeIfAbsent(f.getSection(), s -> new long[3]);
            c[1]++;
            c[2] += f.getQuantity();
            BigDecimal[] v = sectionValues.computeIfAbsent(f.getSection(), s -> zeros());
            if (f.getEstimatedValue() != null) v[1] = v[1].add(f.getEstimatedValue());
        }
        List<SectionTotal> bySection = sectionCounts.entrySet().stream()
                .map(e -> {
                    BigDecimal[] v = sectionValues.get(e.getKey());
                    return new SectionTotal(e.getKey(), e.getValue()[0], v[0], e.getValue()[1], e.getValue()[2], v[1]);
                })
                .sorted(Comparator.comparingLong((SectionTotal s) -> s.thefts() + s.finds()).reversed())
                .toList();

        // Sitios concretos: se agrupa el texto normalizado y se muestra la forma más usada
        Map<String, List<PackagingFindEntity>> byPlace = finds.stream().collect(Collectors.groupingBy(
                f -> f.getZone() + "|" + f.getLocation().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")));
        List<LocationTotal> topLocations = byPlace.values().stream()
                .map(list -> new LocationTotal(list.get(0).getZone(), list.get(0).getLocation(), list.size(),
                        list.stream().mapToLong(PackagingFindEntity::getQuantity).sum()))
                .sorted(Comparator.comparingLong(LocationTotal::finds).thenComparingLong(LocationTotal::items).reversed())
                .limit(10)
                .toList();

        List<Count> byHour = IntStream.range(0, 24)
                .mapToObj(h -> new Count(String.valueOf(h), thefts.stream().filter(t -> t.getOccurredAt().getHour() == h).count()))
                .toList();
        List<Count> byWeekday = IntStream.rangeClosed(1, 7)
                .mapToObj(d -> new Count(String.valueOf(d),
                        thefts.stream().filter(t -> t.getOccurredAt().getDayOfWeek().getValue() == d).count()))
                .toList();

        long withProfile = thefts.stream().filter(t -> t.getSuspectSex() != null || t.getSuspectAge() != null
                || t.getSuspectsCount() != null || t.getMethod() != null).count();

        return new TheftAnalysis(
                window,
                thefts.size(),
                finds.size(),
                bySection,
                countBy(finds, f -> f.getZone().name()),
                topLocations,
                countBy(thefts, t -> name(t.getSuspectSex())),
                countBy(thefts, t -> name(t.getSuspectAge())),
                countBy(thefts, t -> t.getSuspectsCount() == null ? null
                        : t.getSuspectsCount() == 1 ? "SOLO" : t.getSuspectsCount() == 2 ? "PAREJA" : "GRUPO"),
                countBy(thefts, t -> name(t.getMethod())),
                byHour,
                byWeekday,
                thefts.stream().filter(TheftEntity::isRepeatOffender).count(),
                withProfile);
    }

    private static BigDecimal[] zeros() {
        return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO};
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    /** Recuento por clave, de más a menos; la clave null ("no consta") va al final */
    private static <T> List<Count> countBy(List<T> items, Function<T, String> key) {
        Map<String, Long> counts = new HashMap<>();
        for (T item : items) {
            counts.merge(key.apply(item), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new Count(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing((Count c) -> c.key() == null).thenComparing(Count::count, Comparator.reverseOrder()))
                .toList();
    }

    private TheftEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Hurto no encontrado"));
    }
}
