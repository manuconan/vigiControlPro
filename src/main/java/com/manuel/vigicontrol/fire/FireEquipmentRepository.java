package com.manuel.vigicontrol.fire;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface FireEquipmentRepository extends JpaRepository<FireEquipmentEntity, Long>, JpaSpecificationExecutor<FireEquipmentEntity> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    long countByActiveTrueAndNextReviewBefore(LocalDate today);

    /** Equipos activos sin ninguna comprobación desde una fecha */
    @Query("""
            SELECT COUNT(e) FROM FireEquipmentEntity e
            WHERE e.active = true
              AND NOT EXISTS (SELECT c FROM FireCheckEntity c WHERE c.equipment = e AND c.checkedAt >= :since)
            """)
    long countUncheckedSince(@Param("since") LocalDateTime since);

    /** Equipos activos cuya última comprobación fue con deficiencia */
    @Query("""
            SELECT COUNT(e) FROM FireEquipmentEntity e
            WHERE e.active = true
              AND EXISTS (SELECT c FROM FireCheckEntity c
                          WHERE c.equipment = e
                            AND c.result = com.manuel.vigicontrol.fire.FireCheckEntity.Result.DEFICIENCIA
                            AND c.checkedAt = (SELECT MAX(c2.checkedAt) FROM FireCheckEntity c2 WHERE c2.equipment = e))
            """)
    long countWithDeficiency();
}
