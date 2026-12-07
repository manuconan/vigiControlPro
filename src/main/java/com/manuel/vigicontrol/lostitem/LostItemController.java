package com.manuel.vigicontrol.lostitem;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.lostitem.LostItemDtos.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lost-items")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Objetos perdidos")
public class LostItemController {

    private final LostItemService service;

    /** Ejemplo: /lost-items?status=EN_CUSTODIA&longInCustody=true */
    @GetMapping
    public PageResponse<LostItemResponse> search(
            @ParameterObject LostItemFilter filter,
            @ParameterObject @PageableDefault(sort = "foundAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping("/{id}")
    public LostItemResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<LostItemResponse> create(@Valid @RequestBody LostItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public LostItemResponse update(@PathVariable Long id, @Valid @RequestBody LostItemRequest request) {
        return service.update(id, request);
    }

    /** Entregar al dueño, enviar al ayuntamiento o desechar */
    @PostMapping("/{id}/resolve")
    public LostItemResponse resolve(@PathVariable Long id, @Valid @RequestBody ResolveRequest request) {
        return service.resolve(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
