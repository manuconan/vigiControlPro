package com.manuel.vigicontrol.lostitem;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.BadRequestException;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.lostitem.LostItemDtos.*;
import com.manuel.vigicontrol.lostitem.LostItemEntity.Status;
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
public class LostItemService {

    /** A partir de estos días en custodia se avisa para enviarlo al ayuntamiento o desecharlo */
    public static final int CUSTODY_ALERT_DAYS = 30;

    private static final Set<String> SORT = Set.of("id", "foundAt", "category", "status", "foundZone", "resolvedAt");

    private final LostItemRepository repository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<LostItemResponse> search(LostItemFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toResponse);
    }

    @Transactional(readOnly = true)
    public LostItemResponse get(Long id) {
        return toResponse(find(id));
    }

    public LostItemResponse create(LostItemRequest request) {
        LostItemEntity item = new LostItemEntity();
        apply(item, request);
        item.setStatus(Status.EN_CUSTODIA);
        item.setRegisteredBy(currentUserProvider.getCurrentUser());
        repository.save(item);
        return toResponse(item);
    }

    /** Solo se corrigen datos mientras sigue en custodia */
    public LostItemResponse update(Long id, LostItemRequest request) {
        LostItemEntity item = find(id);
        if (item.getStatus() != Status.EN_CUSTODIA) {
            throw new ConflictException("El objeto ya no está en custodia: no se puede modificar");
        }
        apply(item, request);
        repository.save(item);
        return toResponse(item);
    }

    /**
     * Cierra la custodia. Para entregarlo al dueño hay que anotar su nombre y documento
     * (queda constancia de a quién se le dio).
     */
    public LostItemResponse resolve(Long id, ResolveRequest request) {
        LostItemEntity item = find(id);
        if (item.getStatus() != Status.EN_CUSTODIA) {
            throw new ConflictException("Este objeto ya se cerró como " + item.getStatus());
        }
        if (request.status() == Status.EN_CUSTODIA) {
            throw new BadRequestException("Elige entregado, enviado al ayuntamiento o desechado");
        }
        if (request.status() == Status.ENTREGADO
                && (!hasText(request.ownerName()) || !hasText(request.ownerDocument()))) {
            throw new BadRequestException("Para entregarlo anota el nombre y el DNI/NIE de quien lo recoge");
        }
        item.setStatus(request.status());
        item.setResolvedAt(LocalDateTime.now());
        item.setResolvedBy(currentUserProvider.getCurrentUser());
        item.setOwnerName(trimToNull(request.ownerName()));
        item.setOwnerDocument(trimToNull(request.ownerDocument()));
        item.setOwnerPhone(trimToNull(request.ownerPhone()));
        item.setResolutionNotes(trimToNull(request.notes()));
        repository.save(item);
        return toResponse(item);
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Specification<LostItemEntity> spec(LostItemFilter f) {
        List<Specification<LostItemEntity>> specs = new ArrayList<>();
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (f.category() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("category"), f.category()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("foundZone"), f.zone()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "description", "foundBy", "ownerName", "ownerDocument", "storageLocation"));
        }
        if (Boolean.TRUE.equals(f.longInCustody())) {
            LocalDateTime limit = LocalDateTime.now().minusDays(CUSTODY_ALERT_DAYS);
            specs.add((root, query, cb) -> cb.and(
                    cb.equal(root.get("status"), Status.EN_CUSTODIA),
                    cb.lessThan(root.get("foundAt"), limit)));
        }
        specs.addAll(dayRange("foundAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private void apply(LostItemEntity item, LostItemRequest r) {
        item.setDescription(r.description().trim());
        item.setCategory(r.category());
        item.setFoundAt(r.foundAt());
        item.setFoundZone(r.foundZone());
        item.setFoundBy(trimToNull(r.foundBy()));
        item.setStorageLocation(trimToNull(r.storageLocation()));
    }

    private LostItemResponse toResponse(LostItemEntity i) {
        LocalDateTime end = i.getResolvedAt() != null ? i.getResolvedAt() : LocalDateTime.now();
        long days = Math.max(0, Duration.between(i.getFoundAt(), end).toDays());
        return new LostItemResponse(
                i.getId(), i.getDescription(), i.getCategory(), i.getFoundAt(), i.getFoundZone(), i.getFoundBy(),
                i.getStorageLocation(), i.getStatus(), i.getRegisteredBy().getUsername(), days,
                i.getStatus() == Status.EN_CUSTODIA && days >= CUSTODY_ALERT_DAYS,
                i.getResolvedAt(), i.getResolvedBy() == null ? null : i.getResolvedBy().getUsername(),
                i.getOwnerName(), i.getOwnerDocument(), i.getOwnerPhone(), i.getResolutionNotes(), i.getCreatedAt());
    }

    private LostItemEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Objeto no encontrado"));
    }
}
