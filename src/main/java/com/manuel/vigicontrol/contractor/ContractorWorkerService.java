package com.manuel.vigicontrol.contractor;

import com.manuel.vigicontrol.common.Documents;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.contractor.ContractorWorkerDtos.*;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
public class ContractorWorkerService {

    private static final Set<String> SORT = Set.of("id", "fullName", "document", "company", "active", "createdAt");
    private static final int LOOKUP_LIMIT = 10;

    private final ContractorWorkerRepository repository;
    private final VisitRepository visitRepository;

    @Transactional(readOnly = true)
    public PageResponse<WorkerResponse> search(WorkerFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        Set<String> inside = visitRepository.findDocumentsInside();
        return PageResponse.of(repository.findAll(spec(filter), pageable), w -> toResponse(w, inside));
    }

    /**
     * Búsqueda rápida para el formulario de entrada: solo activos y como mucho 10.
     * Se busca por nombre, empresa o DNI (escrito con o sin puntos y guion).
     */
    @Transactional(readOnly = true)
    public List<WorkerResponse> lookup(String q) {
        if (!hasText(q) || q.trim().length() < 2) {
            return List.of();
        }
        Set<String> inside = visitRepository.findDocumentsInside();
        Specification<ContractorWorkerEntity> onlyActive = (root, query, cb) -> cb.isTrue(root.<Boolean>get("active"));
        Specification<ContractorWorkerEntity> spec = onlyActive.and(matches(q));
        return repository.findAll(spec, PageRequest.of(0, LOOKUP_LIMIT, Sort.by("fullName")))
                .map(w -> toResponse(w, inside))
                .getContent();
    }

    @Transactional(readOnly = true)
    public List<String> companies() {
        return repository.findCompanies();
    }

    /** Para VisitService: se une a su transacción */
    public ContractorWorkerEntity findActive(Long id) {
        ContractorWorkerEntity worker = find(id);
        if (!worker.isActive()) {
            throw new ConflictException(worker.getFullName() + " está dado de baja en el fichero de trabajadores");
        }
        return worker;
    }

    public WorkerResponse create(WorkerRequest request) {
        String document = Documents.normalize(request.document());
        if (repository.existsByDocument(document)) {
            throw new ConflictException("Ya hay un trabajador con el documento " + document);
        }
        ContractorWorkerEntity worker = new ContractorWorkerEntity();
        worker.setCreatedAt(LocalDateTime.now());
        apply(worker, request, document);
        repository.save(worker);
        return toResponse(worker, visitRepository.findDocumentsInside());
    }

    public WorkerResponse update(Long id, WorkerRequest request) {
        ContractorWorkerEntity worker = find(id);
        String document = Documents.normalize(request.document());
        if (repository.existsByDocumentAndIdNot(document, id)) {
            throw new ConflictException("Ya hay otro trabajador con el documento " + document);
        }
        apply(worker, request, document);
        repository.save(worker);
        return toResponse(worker, visitRepository.findDocumentsInside());
    }

    /** Solo se borra si nunca ha entrado; si tiene visitas, se desactiva para conservar el historial */
    public void delete(Long id) {
        ContractorWorkerEntity worker = find(id);
        if (visitRepository.existsByWorkerId(id)) {
            throw new ConflictException(worker.getFullName()
                    + " tiene entradas registradas. Desactívalo en lugar de borrarlo");
        }
        repository.delete(worker);
    }

    private void apply(ContractorWorkerEntity w, WorkerRequest r, String document) {
        w.setFullName(r.fullName().trim());
        w.setDocument(document);
        w.setCompany(r.company().trim());
        w.setActive(r.active() == null || r.active());
        w.setNotes(trimToNull(r.notes()));
        w.setUpdatedAt(LocalDateTime.now());
    }

    private Specification<ContractorWorkerEntity> spec(WorkerFilter f) {
        List<Specification<ContractorWorkerEntity>> specs = new ArrayList<>();
        if (hasText(f.q())) {
            specs.add(matches(f.q()));
        }
        if (hasText(f.company())) {
            specs.add((root, query, cb) -> cb.equal(cb.lower(root.<String>get("company")), f.company().trim().toLowerCase()));
        }
        if (f.active() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("active"), f.active()));
        }
        return Specification.allOf(specs);
    }

    /** Nombre o empresa que contengan el texto, o DNI que empiece por él */
    private static Specification<ContractorWorkerEntity> matches(String text) {
        Specification<ContractorWorkerEntity> byText = QueryUtils.textSearch(text, "fullName", "company");
        return byText.or(documentStartsWith(text));
    }

    /** "75.248" encuentra 75248392M: se compara con el texto ya normalizado */
    private static Specification<ContractorWorkerEntity> documentStartsWith(String text) {
        String normalized = Documents.normalize(text.trim());
        if (normalized.isEmpty()) {
            return (root, query, cb) -> cb.disjunction();
        }
        return (root, query, cb) -> cb.like(root.<String>get("document"), containsPattern(normalized).substring(1).toUpperCase(), '\\');
    }

    private WorkerResponse toResponse(ContractorWorkerEntity w, Set<String> inside) {
        return new WorkerResponse(w.getId(), w.getFullName(), w.getDocument(), w.getCompany(), w.isActive(),
                w.getNotes(), inside.contains(w.getDocument()), w.getCreatedAt());
    }

    private ContractorWorkerEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Trabajador no encontrado"));
    }
}
