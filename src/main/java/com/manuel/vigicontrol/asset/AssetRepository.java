package com.manuel.vigicontrol.asset;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;

public interface AssetRepository extends JpaRepository<AssetEntity, Long>, JpaSpecificationExecutor<AssetEntity> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    long countByCategoryInAndStatus(Collection<AssetCategory> categories, AssetStatus status);

    /** EPIs en uso que no se pueden entregar: no aptos, caducados o con la revisión vencida */
    @Query("""
            SELECT COUNT(a) FROM AssetEntity a
            WHERE a.category IN :categories
              AND a.status <> com.manuel.vigicontrol.asset.AssetStatus.BAJA
              AND (a.status = com.manuel.vigicontrol.asset.AssetStatus.NO_APTO
                   OR a.expiryDate < :today
                   OR a.nextInspection < :today)
            """)
    long countNeedingAttention(@Param("categories") Collection<AssetCategory> categories,
                               @Param("today") LocalDate today);
}
