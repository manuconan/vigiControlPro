package com.manuel.vigicontrol.asset;

import com.manuel.vigicontrol.asset.AssetDtos.*;
import com.manuel.vigicontrol.common.PageResponse;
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

/**
 * Llaves y EPIs. Cualquier vigilante entrega y recoge; el inventario lo mantienen
 * supervisores y administradores.
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Llaves y EPIs")
public class AssetController {

    private static final String MANAGER = "hasAnyRole('ADMIN','SUPERVISOR')";

    private final AssetService assetService;

    /** Ejemplo: /assets?group=EPIS&attention=true */
    @GetMapping("/assets")
    public PageResponse<AssetResponse> search(
            @ParameterObject AssetFilter filter,
            @ParameterObject @PageableDefault(size = 50, sort = "code") Pageable pageable) {
        return assetService.search(filter, pageable);
    }

    @GetMapping("/assets/{id}")
    public AssetResponse get(@PathVariable Long id) {
        return assetService.get(id);
    }

    @PostMapping("/assets")
    @PreAuthorize(MANAGER)
    public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.create(request));
    }

    @PutMapping("/assets/{id}")
    @PreAuthorize(MANAGER)
    public AssetResponse update(@PathVariable Long id, @Valid @RequestBody AssetRequest request) {
        return assetService.update(id, request);
    }

    @PatchMapping("/assets/{id}/status")
    @PreAuthorize(MANAGER)
    public AssetResponse setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return assetService.setStatus(id, request.status());
    }

    @DeleteMapping("/assets/{id}")
    @PreAuthorize(MANAGER)
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        assetService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Entregar la llave o el EPI a una persona */
    @PostMapping("/assets/{id}/loans")
    public ResponseEntity<LoanResponse> lend(@PathVariable Long id, @Valid @RequestBody LoanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.lend(id, request));
    }

    /** Recoger (devolución) */
    @PostMapping("/asset-loans/{loanId}/return")
    public LoanResponse returnLoan(@PathVariable Long loanId, @Valid @RequestBody ReturnRequest request) {
        return assetService.returnLoan(loanId, request);
    }

    /** Historial de entregas. Ejemplo: /asset-loans?group=LLAVES&open=true */
    @GetMapping("/asset-loans")
    public PageResponse<LoanResponse> searchLoans(
            @ParameterObject LoanFilter filter,
            @ParameterObject @PageableDefault(sort = "deliveredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return assetService.searchLoans(filter, pageable);
    }
}
