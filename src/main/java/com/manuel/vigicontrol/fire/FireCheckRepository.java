package com.manuel.vigicontrol.fire;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface FireCheckRepository extends JpaRepository<FireCheckEntity, Long> {

    @EntityGraph(attributePaths = "checkedBy")
    Page<FireCheckEntity> findByEquipmentId(Long equipmentId, Pageable pageable);

    /** Última comprobación de cada equipo de la lista */
    @EntityGraph(attributePaths = "checkedBy")
    @Query("""
            SELECT c FROM FireCheckEntity c
            WHERE c.equipment.id IN :ids
              AND c.checkedAt = (SELECT MAX(c2.checkedAt) FROM FireCheckEntity c2 WHERE c2.equipment = c.equipment)
            """)
    List<FireCheckEntity> findLatest(@Param("ids") Collection<Long> ids);

    boolean existsByCheckedById(Long userId);
}
