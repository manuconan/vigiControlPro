package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindFilter;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindRequest;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.manuel.vigicontrol.common.QueryUtils.*;

@Service
@RequiredArgsConstructor
@Transactional
public class PackagingFindService {

    private static final Set<String> SORT = Set.of("id", "foundAt", "zone", "section", "quantity", "estimatedValue");

    private final PackagingFindRepository repository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<PackagingFindResponse> search(PackagingFindFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toResponse);
    }

    public PackagingFindResponse create(PackagingFindRequest request) {
        PackagingFindEntity find = new PackagingFindEntity();
        apply(find, request);
        find.setRegisteredBy(currentUserProvider.getCurrentUser());
        repository.save(find);
        return toResponse(find);
    }

    public PackagingFindResponse update(Long id, PackagingFindRequest request) {
        PackagingFindEntity find = find(id);
        apply(find, request);
        repository.save(find);
        return toResponse(find);
    }

    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Specification<PackagingFindEntity> spec(PackagingFindFilter f) {
        List<Specification<PackagingFindEntity>> specs = new ArrayList<>();
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (f.section() != null && !f.section().isEmpty()) {
            specs.add((root, query, cb) -> root.get("section").in(f.section()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "product", "location", "notes"));
        }
        specs.addAll(dayRange("foundAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private void apply(PackagingFindEntity f, PackagingFindRequest r) {
        f.setFoundAt(r.foundAt());
        f.setZone(r.zone());
        f.setLocation(r.location().trim());
        f.setSection(r.section());
        // opcional: muchas veces solo aparece el blíster vacío (la columna es NOT NULL desde V5 -> "")
        f.setProduct(r.product() == null ? "" : r.product().trim());
        f.setQuantity(r.quantity());
        f.setEstimatedValue(r.estimatedValue());
        f.setNotes(trimToNull(r.notes()));
    }

    private PackagingFindResponse toResponse(PackagingFindEntity f) {
        return new PackagingFindResponse(f.getId(), f.getFoundAt(), f.getZone(), f.getLocation(), f.getSection(),
                f.getProduct(), f.getQuantity(), f.getEstimatedValue(), f.getRegisteredBy().getUsername(), f.getNotes(),
                f.getCreatedAt());
    }

    private PackagingFindEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Registro no encontrado"));
    }
}
