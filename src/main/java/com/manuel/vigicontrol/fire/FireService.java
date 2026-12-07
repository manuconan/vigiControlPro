package com.manuel.vigicontrol.fire;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.fire.FireCheckEntity.Result;
import com.manuel.vigicontrol.fire.FireDtos.*;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.manuel.vigicontrol.common.QueryUtils.*;

/** Medios de protección contra incendios y sus comprobaciones periódicas */
@Service
@RequiredArgsConstructor
@Transactional
public class FireService {

    /** Cada cuántos días debe comprobar seguridad cada equipo */
    public static final int CHECK_INTERVAL_DAYS = 30;

    private static final Set<String> SORT = Set.of("id", "code", "type", "zone", "location", "nextReview");

    private final FireEquipmentRepository equipmentRepository;
    private final FireCheckRepository checkRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<EquipmentResponse> search(EquipmentFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        Page<FireEquipmentEntity> page = equipmentRepository.findAll(spec(filter), pageable);
        Map<Long, FireCheckEntity> latest = latestChecks(page.getContent().stream().map(FireEquipmentEntity::getId).toList());
        return PageResponse.of(page, e -> toResponse(e, latest.get(e.getId())));
    }

    @Transactional(readOnly = true)
    public EquipmentResponse get(Long id) {
        FireEquipmentEntity e = find(id);
        return toResponse(e, latestChecks(List.of(id)).get(id));
    }

    public EquipmentResponse create(EquipmentRequest request) {
        if (equipmentRepository.existsByCodeIgnoreCase(request.code().trim())) {
            throw new ConflictException("Ya existe un equipo con el código " + request.code().trim());
        }
        FireEquipmentEntity e = new FireEquipmentEntity();
        apply(e, request);
        equipmentRepository.save(e);
        return toResponse(e, null);
    }

    public EquipmentResponse update(Long id, EquipmentRequest request) {
        FireEquipmentEntity e = find(id);
        if (equipmentRepository.existsByCodeIgnoreCaseAndIdNot(request.code().trim(), id)) {
            throw new ConflictException("Ya existe otro equipo con el código " + request.code().trim());
        }
        apply(e, request);
        equipmentRepository.save(e);
        return toResponse(e, latestChecks(List.of(id)).get(id));
    }

    /** Borra el equipo y su historial de comprobaciones (para conservarlo, desactívalo) */
    public void delete(Long id) {
        equipmentRepository.delete(find(id));
    }

    public CheckResponse addCheck(Long equipmentId, CheckRequest request) {
        FireEquipmentEntity e = find(equipmentId);
        if (!e.isActive()) {
            throw new ConflictException("El equipo " + e.getCode() + " está desactivado");
        }
        FireCheckEntity check = new FireCheckEntity();
        check.setEquipment(e);
        check.setCheckedAt(LocalDateTime.now());
        check.setCheckedBy(currentUserProvider.getCurrentUser());
        check.setResult(request.result());
        check.setNotes(trimToNull(request.notes()));
        checkRepository.save(check);
        return toResponse(check);
    }

    @Transactional(readOnly = true)
    public PageResponse<CheckResponse> checks(Long equipmentId, Pageable pageable) {
        find(equipmentId);
        return PageResponse.of(checkRepository.findByEquipmentId(equipmentId, pageable), this::toResponse);
    }

    private Map<Long, FireCheckEntity> latestChecks(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        // Si dos comprobaciones tienen la misma hora exacta, se queda con la de id mayor
        return checkRepository.findLatest(ids).stream()
                .collect(Collectors.toMap(c -> c.getEquipment().getId(), Function.identity(),
                        (a, b) -> a.getId() > b.getId() ? a : b));
    }

    private Specification<FireEquipmentEntity> spec(EquipmentFilter f) {
        List<Specification<FireEquipmentEntity>> specs = new ArrayList<>();
        if (notEmpty(f.type())) {
            specs.add((root, query, cb) -> root.get("type").in(f.type()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (f.active() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("active"), f.active()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "code", "location", "notes"));
        }
        if (Boolean.TRUE.equals(f.attention())) {
            LocalDate today = LocalDate.now();
            LocalDateTime since = LocalDateTime.now().minusDays(CHECK_INTERVAL_DAYS);
            specs.add((root, query, cb) -> {
                // ¿Alguna comprobación reciente?
                Subquery<Long> recent = query.subquery(Long.class);
                var r = recent.from(FireCheckEntity.class);
                recent.select(r.get("id")).where(cb.equal(r.get("equipment"), root), cb.greaterThanOrEqualTo(r.get("checkedAt"), since));

                // ¿La última comprobación fue con deficiencia?
                Subquery<LocalDateTime> lastDate = query.subquery(LocalDateTime.class);
                var l = lastDate.from(FireCheckEntity.class);
                lastDate.select(cb.greatest(l.<LocalDateTime>get("checkedAt"))).where(cb.equal(l.get("equipment"), root));
                Subquery<Long> deficient = query.subquery(Long.class);
                var d = deficient.from(FireCheckEntity.class);
                deficient.select(d.get("id")).where(
                        cb.equal(d.get("equipment"), root),
                        cb.equal(d.get("result"), Result.DEFICIENCIA),
                        cb.equal(d.get("checkedAt"), lastDate));

                return cb.and(
                        cb.isTrue(root.<Boolean>get("active")),
                        cb.or(cb.lessThan(root.get("nextReview"), today), cb.not(cb.exists(recent)), cb.exists(deficient)));
            });
        }
        return Specification.allOf(specs);
    }

    private void apply(FireEquipmentEntity e, EquipmentRequest r) {
        e.setCode(r.code().trim().toUpperCase());
        e.setType(r.type());
        e.setLocation(r.location().trim());
        e.setZone(r.zone());
        e.setNextReview(r.nextReview());
        e.setActive(r.active());
        e.setNotes(trimToNull(r.notes()));
    }

    private EquipmentResponse toResponse(FireEquipmentEntity e, FireCheckEntity last) {
        LocalDate today = LocalDate.now();
        boolean reviewOverdue = e.isActive() && e.getNextReview() != null && e.getNextReview().isBefore(today);
        boolean checkOverdue = e.isActive()
                && (last == null || last.getCheckedAt().isBefore(LocalDateTime.now().minusDays(CHECK_INTERVAL_DAYS)));
        boolean deficiency = e.isActive() && last != null && last.getResult() == Result.DEFICIENCIA;
        return new EquipmentResponse(e.getId(), e.getCode(), e.getType(), e.getLocation(), e.getZone(),
                e.getNextReview(), e.isActive(), e.getNotes(), last == null ? null : toResponse(last),
                reviewOverdue, checkOverdue, deficiency);
    }

    private CheckResponse toResponse(FireCheckEntity c) {
        return new CheckResponse(c.getId(), c.getEquipment().getId(), c.getCheckedAt(),
                c.getCheckedBy().getUsername(), c.getResult(), c.getNotes());
    }

    private FireEquipmentEntity find(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new NotFoundException("Equipo no encontrado"));
    }
}
