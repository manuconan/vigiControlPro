package com.manuel.vigicontrol.visit;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.Documents;
import com.manuel.vigicontrol.contractor.ContractorWorkerEntity;
import com.manuel.vigicontrol.contractor.ContractorWorkerService;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.visit.VisitDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.manuel.vigicontrol.common.QueryUtils.*;

@Service
@RequiredArgsConstructor
@Transactional
public class VisitService {

    private static final Set<String> SORT = Set.of("id", "enteredAt", "exitedAt", "visitorName", "company", "visitorType");

    private final VisitRepository repository;
    private final CurrentUserProvider currentUserProvider;
    private final ContractorWorkerService workerService;

    @Transactional(readOnly = true)
    public PageResponse<VisitResponse> search(VisitFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toResponse);
    }

    /** Registra la entrada (hora actual) */
    public VisitResponse registerEntry(VisitRequest request) {
        String badge = trimToNull(request.badge());
        if (badge != null && repository.existsByBadgeIgnoreCaseAndExitedAtIsNull(badge)) {
            throw new ConflictException("La tarjeta " + badge + " la tiene otra persona que sigue dentro");
        }
        VisitEntity visit = new VisitEntity();
        apply(visit, request);
        if (repository.existsByDocumentIgnoreCaseAndExitedAtIsNull(visit.getDocument())) {
            throw new ConflictException(visit.getVisitorName() + " (" + visit.getDocument()
                    + ") ya está dentro: registra antes su salida");
        }
        visit.setEnteredAt(LocalDateTime.now());
        visit.setRegisteredBy(currentUserProvider.getCurrentUser());
        repository.save(visit);
        return toResponse(visit);
    }

    /** Corrige los datos (no las horas) */
    public VisitResponse update(Long id, VisitRequest request) {
        VisitEntity visit = find(id);
        String badge = trimToNull(request.badge());
        if (badge != null && visit.isInside() && repository.existsByBadgeIgnoreCaseAndExitedAtIsNullAndIdNot(badge, id)) {
            throw new ConflictException("La tarjeta " + badge + " la tiene otra persona que sigue dentro");
        }
        apply(visit, request);
        repository.save(visit);
        return toResponse(visit);
    }

    /** Registra la salida (y la devolución de la tarjeta) */
    public VisitResponse registerExit(Long id, ExitRequest request) {
        VisitEntity visit = find(id);
        if (!visit.isInside()) {
            throw new ConflictException("La salida ya se registró a las " + visit.getExitedAt().toLocalTime().withNano(0));
        }
        visit.setExitedAt(LocalDateTime.now());
        visit.setExitRegisteredBy(currentUserProvider.getCurrentUser());
        if (request != null && hasText(request.notes())) {
            String previous = visit.getNotes();
            String exitNote = "Salida: " + request.notes().trim();
            visit.setNotes(previous == null ? exitNote : truncate(previous + " | " + exitNote, 500));
        }
        repository.save(visit);
        return toResponse(visit);
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    /**
     * Cierra las entradas que se quedaron abiertas de días anteriores
     * (alguien se fue sin avisar o no se le dio salida).
     * <p>
     * El "día de trabajo" cambia a la hora {@code changeHour} (p. ej. las 5:00), no a medianoche:
     * así una contrata que entra a las 22:00 y sale a las 2:00 no se cierra a las 0:00.
     * Ejemplo con changeHour = 5: a las 6:00 del día 10 se cierra todo lo que entró antes del día 10;
     * a las 3:00 del día 10 todavía es "el día 9", así que solo se cierra lo anterior al día 9.
     *
     * @return cuántas visitas se han cerrado
     */
    public int closeForgottenVisits(LocalDateTime now, int changeHour) {
        LocalDateTime limit = now.minusHours(changeHour).toLocalDate().atStartOfDay();
        return repository.closeForgotten(limit, now);
    }

    private Specification<VisitEntity> spec(VisitFilter f) {
        List<Specification<VisitEntity>> specs = new ArrayList<>();
        if (f.inside() != null) {
            specs.add((root, query, cb) -> f.inside() ? cb.isNull(root.get("exitedAt")) : cb.isNotNull(root.get("exitedAt")));
        }
        if (notEmpty(f.type())) {
            specs.add((root, query, cb) -> root.get("visitorType").in(f.type()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "visitorName", "document", "company", "vehiclePlate", "badge", "host"));
        }
        if (f.autoClosed() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("autoClosed"), f.autoClosed()));
        }
        specs.addAll(dayRange("enteredAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private void apply(VisitEntity v, VisitRequest r) {
        ContractorWorkerEntity worker = null;
        if (r.workerId() != null) {
            // Al corregir una visita antigua se respeta el trabajador aunque ya esté dado de baja
            boolean same = v.getWorker() != null && v.getWorker().getId().equals(r.workerId());
            worker = same ? v.getWorker() : workerService.findActive(r.workerId());
        }
        v.setWorker(worker);
        if (worker != null) {
            // Los datos de la ficha mandan: así no hay erratas en el DNI
            v.setVisitorName(worker.getFullName());
            v.setDocument(worker.getDocument());
            v.setCompany(worker.getCompany());
        } else {
            v.setVisitorName(r.visitorName().trim());
            v.setDocument(Documents.normalize(r.document().trim()));
            v.setCompany(trimToNull(r.company()));
        }
        v.setVisitorType(r.visitorType());
        v.setReason(r.reason().trim());
        v.setHost(trimToNull(r.host()));
        v.setBadge(trimToNull(r.badge()));
        v.setVehiclePlate(r.vehiclePlate() == null ? null : trimToNull(r.vehiclePlate().toUpperCase()));
        v.setNotes(trimToNull(r.notes()));
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    private VisitResponse toResponse(VisitEntity v) {
        return new VisitResponse(
                v.getId(), v.getVisitorName(), v.getDocument(), v.getCompany(), v.getVisitorType(), v.getReason(),
                v.getHost(), v.getBadge(), v.getVehiclePlate(), v.getEnteredAt(), v.getExitedAt(), v.isInside(),
                v.getRegisteredBy().getUsername(),
                v.getExitRegisteredBy() == null ? null : v.getExitRegisteredBy().getUsername(),
                v.getNotes(),
                v.getWorker() == null ? null : v.getWorker().getId(),
                v.isAutoClosed());
    }

    private VisitEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Visita no encontrada"));
    }
}
