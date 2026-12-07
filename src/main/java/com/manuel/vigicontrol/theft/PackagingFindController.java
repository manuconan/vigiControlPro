package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindFilter;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindRequest;
import com.manuel.vigicontrol.theft.TheftDtos.PackagingFindResponse;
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

/** Envoltorios, blísteres y cajas vacías encontrados en tienda */
@RestController
@RequestMapping("/packaging-finds")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Hurtos y retenciones")
public class PackagingFindController {

    private final PackagingFindService service;

    @GetMapping
    public PageResponse<PackagingFindResponse> search(
            @ParameterObject PackagingFindFilter filter,
            @ParameterObject @PageableDefault(sort = "foundAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    @PostMapping
    public ResponseEntity<PackagingFindResponse> create(@Valid @RequestBody PackagingFindRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public PackagingFindResponse update(@PathVariable Long id, @Valid @RequestBody PackagingFindRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
