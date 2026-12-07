package com.manuel.vigicontrol.patrol;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.patrol.PatrolDtos.*;
import com.manuel.vigicontrol.patrol.PatrolEntity.Status;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.manuel.vigicontrol.common.QueryUtils.*;

/** Rondas de vigilancia por puntos de control */
@Service
@RequiredArgsConstructor
@Transactional
public class PatrolService {

    private static final Set<String> SORT = Set.of("id", "startedAt", "finishedAt", "status");

    private final PatrolPointRepository pointRepository;
    private final PatrolRepository patrolRepository;
    private final PatrolCheckRepository checkRepository;
    private final CurrentUserProvider currentUserProvider;

    // ------------------------------------------------------------------ Puntos de control

    @Transactional(readOnly = true)
    public List<PointResponse> points(boolean onlyActive) {
        List<PatrolPointEntity> points = onlyActive
                ? pointRepository.findByActiveTrueOrderByPositionAscNameAsc()
                : pointRepository.findAllByOrderByPositionAscNameAsc();
        return points.stream().map(this::toResponse).toList();
    }

    public PointResponse createPoint(PointRequest request) {
        PatrolPointEntity point = new PatrolPointEntity();
        apply(point, request);
        pointRepository.save(point);
        return toResponse(point);
    }

    public PointResponse updatePoint(Long id, PointRequest request) {
        PatrolPointEntity point = findPoint(id);
        apply(point, request);
        pointRepository.save(point);
        return toResponse(point);
    }

    /** Si ya se ha revisado alguna vez, se desactiva en lugar de borrarlo */
    public void deletePoint(Long id) {
        PatrolPointEntity point = findPoint(id);
        if (checkRepository.existsByPointId(id)) {
            throw new ConflictException("Este punto aparece en rondas anteriores. Desactívalo para que no salga en las nuevas");
        }
        pointRepository.delete(point);
    }

    // ------------------------------------------------------------------ Rondas

    @Transactional(readOnly = true)
    public PageResponse<PatrolResponse> search(PatrolFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        Page<PatrolEntity> page = patrolRepository.findAll(spec(filter), pageable);
        Map<Long, long[]> summary = summarize(page.getContent().stream().map(PatrolEntity::getId).toList());
        return PageResponse.of(page, p -> toSummary(p, summary.getOrDefault(p.getId(), new long[]{0, 0})));
    }

    @Transactional(readOnly = true)
    public PatrolResponse get(Long id) {
        return toDetail(findPatrol(id));
    }

    /** Ronda en curso del usuario, si tiene una */
    @Transactional(readOnly = true)
    public Optional<PatrolResponse> current() {
        Long me = currentUserProvider.getCurrentUser().getId();
        return patrolRepository.findFirstByUserIdAndStatus(me, Status.EN_CURSO).map(this::toDetail);
    }

    public PatrolResponse start() {
        UserEntity me = currentUserProvider.getCurrentUser();
        patrolRepository.findFirstByUserIdAndStatus(me.getId(), Status.EN_CURSO).ifPresent(p -> {
            throw new ConflictException("Ya tienes una ronda en curso (#" + p.getId() + "). Termínala antes de empezar otra");
        });
        if (pointRepository.countByActiveTrue() == 0) {
            throw new ConflictException("No hay puntos de control definidos. Un supervisor debe crearlos primero");
        }
        PatrolEntity patrol = new PatrolEntity();
        patrol.setUser(me);
        patrol.setStartedAt(LocalDateTime.now());
        patrol.setStatus(Status.EN_CURSO);
        patrolRepository.save(patrol);
        return toDetail(patrol);
    }

    /** Marca un punto como revisado (si ya lo estaba, se corrige) */
    public PatrolResponse check(Long patrolId, CheckRequest request) {
        PatrolEntity patrol = findOwnInProgress(patrolId);
        PatrolPointEntity point = findPoint(request.pointId());
        if (!point.isActive()) {
            throw new ConflictException("El punto " + point.getName() + " está desactivado");
        }
        PatrolCheckEntity check = checkRepository.findByPatrolIdAndPointId(patrolId, point.getId())
                .orElseGet(() -> {
                    PatrolCheckEntity c = new PatrolCheckEntity();
                    c.setPatrol(patrol);
                    c.setPoint(point);
                    patrol.getChecks().add(c);
                    return c;
                });
        check.setOk(request.ok());
        check.setNotes(trimToNull(request.notes()));
        check.setCheckedAt(LocalDateTime.now());
        checkRepository.save(check);
        return toDetail(patrol);
    }

    /** Termina la ronda: COMPLETADA si se revisaron todos los puntos activos, si no INCOMPLETA */
    public PatrolResponse finish(Long patrolId, FinishRequest request) {
        PatrolEntity patrol = findOwnInProgress(patrolId);
        Set<Long> checked = patrol.getChecks().stream().map(c -> c.getPoint().getId()).collect(Collectors.toSet());
        boolean all = pointRepository.findByActiveTrueOrderByPositionAscNameAsc().stream()
                .allMatch(p -> checked.contains(p.getId()));
        patrol.setStatus(all ? Status.COMPLETADA : Status.INCOMPLETA);
        patrol.setFinishedAt(LocalDateTime.now());
        patrol.setNotes(request == null ? null : trimToNull(request.notes()));
        patrolRepository.save(patrol);
        return toDetail(patrol);
    }

    public void delete(Long id) {
        patrolRepository.delete(findPatrol(id));
    }

    // ------------------------------------------------------------------ Auxiliares

    private PatrolEntity findOwnInProgress(Long patrolId) {
        PatrolEntity patrol = findPatrol(patrolId);
        UserEntity me = currentUserProvider.getCurrentUser();
        if (!patrol.getUser().getId().equals(me.getId()) && !currentUserProvider.isManager(me)) {
            throw new AccessDeniedException("Esta ronda es de otro vigilante");
        }
        if (patrol.getStatus() != Status.EN_CURSO) {
            throw new ConflictException("La ronda ya está terminada");
        }
        return patrol;
    }

    private Specification<PatrolEntity> spec(PatrolFilter f) {
        List<Specification<PatrolEntity>> specs = new ArrayList<>();
        if (f.userId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("user").get("id"), f.userId()));
        }
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (Boolean.TRUE.equals(f.withAnomalies())) {
            specs.add((root, query, cb) -> {
                Subquery<Long> anomaly = query.subquery(Long.class);
                var c = anomaly.from(PatrolCheckEntity.class);
                anomaly.select(c.get("id")).where(cb.equal(c.get("patrol"), root), cb.isFalse(c.<Boolean>get("ok")));
                return cb.exists(anomaly);
            });
        }
        specs.addAll(dayRange("startedAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private Map<Long, long[]> summarize(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Long, long[]> result = new HashMap<>();
        for (Object[] row : checkRepository.summarize(ids)) {
            result.put((Long) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        return result;
    }

    private PatrolResponse toSummary(PatrolEntity p, long[] counts) {
        return new PatrolResponse(p.getId(), p.getUser().getUsername(), p.getStartedAt(), p.getFinishedAt(),
                p.getStatus(), p.getNotes(), counts[0], counts[1], null);
    }

    /**
     * Detalle con todos los puntos: en una ronda en curso, los activos de ahora;
     * en una terminada, además los que se revisaron aunque luego se hayan desactivado.
     */
    private PatrolResponse toDetail(PatrolEntity p) {
        Map<Long, PatrolCheckEntity> checks = p.getChecks().stream()
                .collect(Collectors.toMap(c -> c.getPoint().getId(), Function.identity()));
        List<PatrolPoint> points = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (PatrolPointEntity point : pointRepository.findAllByOrderByPositionAscNameAsc()) {
            PatrolCheckEntity c = checks.get(point.getId());
            if (!point.isActive() && c == null) continue;
            seen.add(point.getId());
            points.add(new PatrolPoint(point.getId(), point.getName(), point.getZone(), point.getInstructions(),
                    c != null, c == null ? null : c.isOk(), c == null ? null : c.getCheckedAt(),
                    c == null ? null : c.getNotes()));
        }
        long anomalies = p.getChecks().stream().filter(c -> !c.isOk()).count();
        return new PatrolResponse(p.getId(), p.getUser().getUsername(), p.getStartedAt(), p.getFinishedAt(),
                p.getStatus(), p.getNotes(), checks.size(), anomalies, points);
    }

    private void apply(PatrolPointEntity point, PointRequest r) {
        point.setName(r.name().trim());
        point.setZone(r.zone());
        point.setInstructions(trimToNull(r.instructions()));
        point.setPosition(r.position());
        point.setActive(r.active());
    }

    private PointResponse toResponse(PatrolPointEntity p) {
        return new PointResponse(p.getId(), p.getName(), p.getZone(), p.getInstructions(), p.getPosition(), p.isActive());
    }

    private PatrolPointEntity findPoint(Long id) {
        return pointRepository.findById(id).orElseThrow(() -> new NotFoundException("Punto de control no encontrado"));
    }

    private PatrolEntity findPatrol(Long id) {
        return patrolRepository.findById(id).orElseThrow(() -> new NotFoundException("Ronda no encontrada"));
    }
}
