package com.manuel.vigicontrol.shift.repository;

import com.manuel.vigicontrol.shift.entity.ShiftEntity;
import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ShiftRepository extends JpaRepository<ShiftEntity, Long>, JpaSpecificationExecutor<ShiftEntity> {

    @Override
    @EntityGraph(attributePaths = "user")
    Page<ShiftEntity> findAll(Specification<ShiftEntity> spec, Pageable pageable);

    boolean existsByUserId(Long userId);

    /**
     * ¿Tiene el usuario otro turno (no cancelado) que se solape con [start, end)?
     * excludeId permite ignorar el propio turno al editarlo (usar -1 al crear).
     */
    @Query("""
            SELECT COUNT(s) > 0 FROM ShiftEntity s
            WHERE s.user.id = :userId
              AND s.id <> :excludeId
              AND s.status <> :cancelled
              AND s.startTime < :end
              AND s.endTime > :start
            """)
    boolean existsOverlapping(@Param("userId") Long userId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("excludeId") Long excludeId,
                              @Param("cancelled") ShiftStatus cancelled);
}
