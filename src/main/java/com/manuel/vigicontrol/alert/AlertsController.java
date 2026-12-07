package com.manuel.vigicontrol.alert;

import com.manuel.vigicontrol.asset.AssetCategory;
import com.manuel.vigicontrol.asset.AssetLoanRepository;
import com.manuel.vigicontrol.asset.AssetRepository;
import com.manuel.vigicontrol.asset.AssetStatus;
import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.fire.FireEquipmentRepository;
import com.manuel.vigicontrol.fire.FireService;
import com.manuel.vigicontrol.handover.HandoverService;
import com.manuel.vigicontrol.lostitem.LostItemEntity;
import com.manuel.vigicontrol.lostitem.LostItemRepository;
import com.manuel.vigicontrol.lostitem.LostItemService;
import com.manuel.vigicontrol.maintenance.MaintenanceRequestEntity;
import com.manuel.vigicontrol.maintenance.MaintenanceRequestRepository;
import com.manuel.vigicontrol.patrol.PatrolEntity;
import com.manuel.vigicontrol.patrol.PatrolRepository;
import com.manuel.vigicontrol.visit.VisitRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Resumen de todo lo que requiere atención, para el panel de inicio y los contadores del menú.
 * Solo devuelve números: cada pantalla tiene su filtro para ver el detalle.
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','VIGILANTE')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Avisos")
public class AlertsController {

    private final AssetRepository assetRepository;
    private final AssetLoanRepository loanRepository;
    private final LostItemRepository lostItemRepository;
    private final VisitRepository visitRepository;
    private final MaintenanceRequestRepository maintenanceRepository;
    private final HandoverService handoverService;
    private final PatrolRepository patrolRepository;
    private final FireEquipmentRepository fireRepository;
    private final CurrentUserProvider currentUserProvider;

    public record Alerts(
            long keysOut,
            long keysOverdue,
            long episOut,
            long episOverdue,
            /** EPIs no aptos, caducados o con la revisión vencida */
            long episNotUsable,
            long lostItemsInCustody,
            long lostItemsLong,
            long visitorsInside,
            long maintenancePending,
            long handoverUnread,
            long handoverUnreadImportant,
            long patrolsInProgress,
            /** Fin de la última ronda terminada (null si nunca) */
            LocalDateTime lastPatrolFinishedAt,
            long fireReviewOverdue,
            long fireUnchecked,
            long fireDeficiencies
    ) {
    }

    @GetMapping("/alerts")
    @Transactional(readOnly = true)
    public Alerts alerts() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        List<AssetCategory> keys = AssetCategory.Group.LLAVES.categories();
        List<AssetCategory> epis = AssetCategory.Group.EPIS.categories();
        Long me = currentUserProvider.getCurrentUser().getId();

        return new Alerts(
                assetRepository.countByCategoryInAndStatus(keys, AssetStatus.PRESTADO),
                loanRepository.countOverdue(keys, now),
                assetRepository.countByCategoryInAndStatus(epis, AssetStatus.PRESTADO),
                loanRepository.countOverdue(epis, now),
                assetRepository.countNeedingAttention(epis, today),
                lostItemRepository.countByStatus(LostItemEntity.Status.EN_CUSTODIA),
                lostItemRepository.countByStatusAndFoundAtBefore(LostItemEntity.Status.EN_CUSTODIA,
                        now.minusDays(LostItemService.CUSTODY_ALERT_DAYS)),
                visitRepository.countByExitedAtIsNull(),
                maintenanceRepository.countByStatusIn(List.of(
                        MaintenanceRequestEntity.Status.PENDIENTE, MaintenanceRequestEntity.Status.EN_PROCESO)),
                handoverService.countUnread(me, false),
                handoverService.countUnread(me, true),
                patrolRepository.countByStatus(PatrolEntity.Status.EN_CURSO),
                patrolRepository.findLastFinishedAt(),
                fireRepository.countByActiveTrueAndNextReviewBefore(today),
                fireRepository.countUncheckedSince(now.minusDays(FireService.CHECK_INTERVAL_DAYS)),
                fireRepository.countWithDeficiency());
    }
}
