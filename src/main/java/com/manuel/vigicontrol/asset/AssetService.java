package com.manuel.vigicontrol.asset;

import com.manuel.vigicontrol.asset.AssetDtos.*;
import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.BadRequestException;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.manuel.vigicontrol.common.QueryUtils.*;

/**
 * Inventario de llaves y EPIs y su control de entregas y devoluciones.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AssetService {

    private static final Set<String> ASSET_SORT = Set.of("id", "code", "name", "category", "status", "zone",
            "nextInspection", "expiryDate", "createdAt");
    private static final Set<String> LOAN_SORT = Set.of("id", "deliveredAt", "dueAt", "returnedAt", "holderName");

    private final AssetRepository assetRepository;
    private final AssetLoanRepository loanRepository;
    private final CurrentUserProvider currentUserProvider;

    // ------------------------------------------------------------------ Inventario

    @Transactional(readOnly = true)
    public PageResponse<AssetResponse> search(AssetFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, ASSET_SORT);
        Page<AssetEntity> page = assetRepository.findAll(assetSpec(filter), pageable);

        // Préstamos abiertos de toda la página con una sola consulta
        Map<Long, AssetLoanEntity> openLoans = loanRepository
                .findByAssetIdInAndReturnedAtIsNull(page.getContent().stream().map(AssetEntity::getId).toList())
                .stream()
                .collect(Collectors.toMap(l -> l.getAsset().getId(), Function.identity()));

        return PageResponse.of(page, a -> toResponse(a, openLoans.get(a.getId())));
    }

    @Transactional(readOnly = true)
    public AssetResponse get(Long id) {
        AssetEntity asset = findAsset(id);
        return toResponse(asset, openLoanOf(asset));
    }

    public AssetResponse create(AssetRequest request) {
        if (assetRepository.existsByCodeIgnoreCase(request.code().trim())) {
            throw new ConflictException("Ya existe un elemento con el código " + request.code().trim());
        }
        AssetEntity asset = new AssetEntity();
        apply(asset, request);
        asset.setStatus(AssetStatus.DISPONIBLE);
        assetRepository.save(asset);
        return toResponse(asset, null);
    }

    public AssetResponse update(Long id, AssetRequest request) {
        AssetEntity asset = findAsset(id);
        if (assetRepository.existsByCodeIgnoreCaseAndIdNot(request.code().trim(), id)) {
            throw new ConflictException("Ya existe otro elemento con el código " + request.code().trim());
        }
        if (asset.getCategory().isKey() != request.category().isKey()) {
            throw new BadRequestException("No se puede convertir una llave en EPI ni al revés: crea un elemento nuevo");
        }
        apply(asset, request);
        assetRepository.save(asset);
        return toResponse(asset, openLoanOf(asset));
    }

    /**
     * Cambio manual de estado (no apto, baja, volver a disponible).
     * PRESTADO solo se consigue entregando el material.
     */
    public AssetResponse setStatus(Long id, AssetStatus status) {
        AssetEntity asset = findAsset(id);
        if (status == AssetStatus.PRESTADO) {
            throw new BadRequestException("Para prestarlo usa la opción Entregar");
        }
        if (asset.getStatus() == AssetStatus.PRESTADO) {
            throw new ConflictException("Está prestado: recógelo antes de cambiar su estado");
        }
        asset.setStatus(status);
        assetRepository.save(asset);
        return toResponse(asset, null);
    }

    /** Solo se borra lo que no tiene historial; si lo tiene, se da de baja */
    public void delete(Long id) {
        AssetEntity asset = findAsset(id);
        if (loanRepository.existsByAssetId(id)) {
            throw new ConflictException("Tiene préstamos registrados. Dale de baja para conservar el historial");
        }
        assetRepository.delete(asset);
    }

    // ------------------------------------------------------------------ Préstamos

    /**
     * Entrega el material. Un EPI caducado o con la revisión vencida no se puede entregar.
     */
    public LoanResponse lend(Long assetId, LoanRequest request) {
        AssetEntity asset = findAsset(assetId);
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        switch (asset.getStatus()) {
            case PRESTADO -> throw new ConflictException("Ya está prestado. Recógelo antes de volver a entregarlo");
            case NO_APTO -> throw new ConflictException("Está marcado como NO APTO: no se puede entregar");
            case BAJA -> throw new ConflictException("Está dado de baja: no se puede entregar");
            case DISPONIBLE -> {
            }
        }
        if (asset.isExpired(today)) {
            throw new ConflictException("Está caducado desde el " + asset.getExpiryDate() + ": no se puede entregar");
        }
        if (asset.isInspectionOverdue(today)) {
            throw new ConflictException("Tiene la revisión vencida desde el " + asset.getNextInspection()
                    + ": no se puede entregar hasta revisarlo");
        }
        if (request.dueAt() != null && !request.dueAt().isAfter(now)) {
            throw new BadRequestException("La hora de devolución debe ser posterior a ahora");
        }

        AssetLoanEntity loan = new AssetLoanEntity();
        loan.setAsset(asset);
        loan.setHolderName(request.holderName().trim());
        loan.setHolderCompany(trimToNull(request.holderCompany()));
        loan.setHolderDocument(trimToNull(request.holderDocument()));
        loan.setReason(trimToNull(request.reason()));
        loan.setDueAt(request.dueAt());
        loan.setDeliveredAt(now);
        loan.setDeliveredBy(currentUserProvider.getCurrentUser());
        loanRepository.save(loan);

        asset.setStatus(AssetStatus.PRESTADO);
        assetRepository.save(asset);
        return toResponse(loan, now);
    }

    /** Recoge el material. Si vuelve dañado queda como NO APTO. */
    public LoanResponse returnLoan(Long loanId, ReturnRequest request) {
        AssetLoanEntity loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Préstamo no encontrado"));
        if (!loan.isOpen()) {
            throw new ConflictException("Este préstamo ya se cerró el " + loan.getReturnedAt().toLocalDate());
        }
        LocalDateTime now = LocalDateTime.now();
        loan.setReturnedAt(now);
        loan.setReceivedBy(currentUserProvider.getCurrentUser());
        loan.setReturnCondition(request.condition());
        loan.setNotes(trimToNull(request.notes()));
        loanRepository.save(loan);

        AssetEntity asset = loan.getAsset();
        asset.setStatus(request.condition() == ReturnCondition.DANADO ? AssetStatus.NO_APTO : AssetStatus.DISPONIBLE);
        assetRepository.save(asset);
        return toResponse(loan, now);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> searchLoans(LoanFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, LOAN_SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        LocalDateTime now = LocalDateTime.now();
        return PageResponse.of(loanRepository.findAll(loanSpec(filter, now), pageable), l -> toResponse(l, now));
    }

    // ------------------------------------------------------------------ Consultas

    private Specification<AssetEntity> assetSpec(AssetFilter f) {
        List<Specification<AssetEntity>> specs = new ArrayList<>();
        if (f.group() != null) {
            specs.add((root, query, cb) -> root.get("category").in(f.group().categories()));
        }
        if (notEmpty(f.category())) {
            specs.add((root, query, cb) -> root.get("category").in(f.category()));
        }
        if (notEmpty(f.status())) {
            specs.add((root, query, cb) -> root.get("status").in(f.status()));
        }
        if (f.zone() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("zone"), f.zone()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "code", "name", "serialNumber", "storageLocation"));
        }
        if (Boolean.TRUE.equals(f.attention())) {
            LocalDate today = LocalDate.now();
            LocalDateTime now = LocalDateTime.now();
            specs.add((root, query, cb) -> {
                Subquery<Long> overdueLoan = query.subquery(Long.class);
                var loan = overdueLoan.from(AssetLoanEntity.class);
                overdueLoan.select(loan.get("id")).where(
                        cb.equal(loan.get("asset"), root),
                        cb.isNull(loan.get("returnedAt")),
                        cb.lessThan(loan.get("dueAt"), now));
                return cb.and(
                        cb.notEqual(root.get("status"), AssetStatus.BAJA),
                        cb.or(
                                cb.equal(root.get("status"), AssetStatus.NO_APTO),
                                cb.lessThan(root.get("expiryDate"), today),
                                cb.lessThan(root.get("nextInspection"), today),
                                cb.exists(overdueLoan)));
            });
        }
        return Specification.allOf(specs);
    }

    private Specification<AssetLoanEntity> loanSpec(LoanFilter f, LocalDateTime now) {
        List<Specification<AssetLoanEntity>> specs = new ArrayList<>();
        if (f.group() != null) {
            specs.add((root, query, cb) -> root.get("asset").get("category").in(f.group().categories()));
        }
        if (f.assetId() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("asset").get("id"), f.assetId()));
        }
        if (f.open() != null) {
            specs.add((root, query, cb) -> f.open() ? cb.isNull(root.get("returnedAt")) : cb.isNotNull(root.get("returnedAt")));
        }
        if (Boolean.TRUE.equals(f.overdue())) {
            specs.add((root, query, cb) -> cb.and(cb.isNull(root.get("returnedAt")), cb.lessThan(root.get("dueAt"), now)));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "holderName", "holderCompany", "holderDocument", "asset.code", "asset.name"));
        }
        specs.addAll(dayRange("deliveredAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    // ------------------------------------------------------------------ Conversión

    private void apply(AssetEntity asset, AssetRequest r) {
        asset.setCode(r.code().trim().toUpperCase());
        asset.setName(r.name().trim());
        asset.setCategory(r.category());
        asset.setZone(r.zone());
        asset.setStorageLocation(trimToNull(r.storageLocation()));
        asset.setSerialNumber(trimToNull(r.serialNumber()));
        asset.setNextInspection(r.nextInspection());
        asset.setExpiryDate(r.expiryDate());
        asset.setNotes(trimToNull(r.notes()));
    }

    private AssetLoanEntity openLoanOf(AssetEntity asset) {
        return loanRepository.findByAssetIdInAndReturnedAtIsNull(List.of(asset.getId())).stream().findFirst().orElse(null);
    }

    private AssetResponse toResponse(AssetEntity a, AssetLoanEntity openLoan) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        boolean expired = a.isExpired(today);
        boolean inspectionOverdue = a.isInspectionOverdue(today);
        return new AssetResponse(
                a.getId(), a.getCode(), a.getName(), a.getCategory(), a.getZone(), a.getStorageLocation(),
                a.getSerialNumber(), a.getNextInspection(), a.getExpiryDate(), a.getStatus(), a.getNotes(),
                expired, inspectionOverdue,
                a.getStatus() == AssetStatus.DISPONIBLE && !expired && !inspectionOverdue,
                openLoan == null ? null : toResponse(openLoan, now),
                a.getCreatedAt(), a.getUpdatedAt());
    }

    private LoanResponse toResponse(AssetLoanEntity l, LocalDateTime now) {
        AssetEntity a = l.getAsset();
        return new LoanResponse(
                l.getId(), a.getId(), a.getCode(), a.getName(), a.getCategory(),
                l.getHolderName(), l.getHolderCompany(), l.getHolderDocument(), l.getReason(),
                l.getDeliveredBy().getUsername(), l.getDeliveredAt(), l.getDueAt(), l.isOverdue(now),
                l.getReturnedAt(), l.getReceivedBy() == null ? null : l.getReceivedBy().getUsername(),
                l.getReturnCondition(), l.getNotes());
    }

    private AssetEntity findAsset(Long id) {
        return assetRepository.findById(id).orElseThrow(() -> new NotFoundException("Elemento no encontrado"));
    }
}
