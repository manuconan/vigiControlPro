package com.manuel.vigicontrol.maintenance;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.incident.repository.IncidentRepository;
import com.manuel.vigicontrol.maintenance.MaintenanceDtos.*;
import com.manuel.vigicontrol.maintenance.MaintenanceRequestEntity.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.manuel.vigicontrol.common.QueryUtils.*;

@Service
@RequiredArgsConstructor
@Transactional
public class MaintenanceService {

    private static final Set<String> SORT = Set.of("id", "sentAt", "status", "recipient", "subject", "updatedAt");

    private final MaintenanceRequestRepository repository;
    private final IncidentRepository incidentRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<MaintenanceResponse> search(MaintenanceFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toResponse);
    }

    @Transactional(readOnly = true)
    public MaintenanceResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public List<Recipient> recipients() {
        return repository.findRecipients();
    }

    public MaintenanceResponse create(MaintenanceRequest request) {
        MaintenanceRequestEntity entity = new MaintenanceRequestEntity();
        apply(entity, request);
        entity.setSentAt(request.sentAt() != null ? request.sentAt() : LocalDateTime.now());
        entity.setSentBy(currentUserProvider.getCurrentUser());
        entity.setStatus(Status.PENDIENTE);
        repository.save(entity);
        return toResponse(entity);
    }

    public MaintenanceResponse update(Long id, MaintenanceRequest request) {
        MaintenanceRequestEntity entity = find(id);
        apply(entity, request);
        if (request.sentAt() != null) {
            entity.setSentAt(request.sentAt());
        }
        repository.save(entity);
        return toResponse(entity);
    }

    /** Seguimiento: en proceso, resuelto o reabrir (pendiente) */
    public MaintenanceResponse setStatus(Long id, StatusRequest request) {
        MaintenanceRequestEntity entity = find(id);
        entity.setStatus(request.status());
        entity.setResolvedAt(request.status() == Status.RESUELTO ? LocalDateTime.now() : null);
        if (hasText(request.notes())) {
            entity.setResponseNotes(request.notes().trim());
        }
        repository.save(entity);
        return toResponse(entity);
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Specification<MaintenanceRequestEntity> spec(MaintenanceFilter f) {
        List<Specification<MaintenanceRequestEntity>> specs = new ArrayList<>();
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (f.incidentId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("incident").get("id"), f.incidentId()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "subject", "recipient", "recipientEmail", "body"));
        }
        specs.addAll(dayRange("sentAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private void apply(MaintenanceRequestEntity e, MaintenanceRequest r) {
        e.setSubject(r.subject().trim());
        e.setRecipient(r.recipient().trim());
        e.setRecipientEmail(r.recipientEmail() == null ? null : trimToNull(r.recipientEmail().toLowerCase()));
        e.setBody(trimToNull(r.body()));
        e.setZone(r.zone());
        IncidentEntity incident = null;
        if (r.incidentId() != null) {
            incident = incidentRepository.findById(r.incidentId())
                    .orElseThrow(() -> new NotFoundException("La incidencia #" + r.incidentId() + " no existe"));
        }
        e.setIncident(incident);
    }

    private MaintenanceResponse toResponse(MaintenanceRequestEntity e) {
        LocalDateTime end = e.getResolvedAt() != null ? e.getResolvedAt() : LocalDateTime.now();
        IncidentEntity incident = e.getIncident();
        return new MaintenanceResponse(
                e.getId(), e.getSubject(), e.getRecipient(), e.getRecipientEmail(), e.getBody(), e.getZone(),
                incident == null ? null : incident.getId(),
                incident == null ? null : incident.getDescription(),
                e.getSentAt(), e.getSentBy().getUsername(), e.getStatus(),
                Math.max(0, Duration.between(e.getSentAt(), end).toDays()),
                e.getResolvedAt(), e.getResponseNotes(), e.getUpdatedAt());
    }

    private MaintenanceRequestEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Aviso a mantenimiento no encontrado"));
    }
}
