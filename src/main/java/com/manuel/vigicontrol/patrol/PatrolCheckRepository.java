package com.manuel.vigicontrol.patrol;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PatrolCheckRepository extends JpaRepository<PatrolCheckEntity, Long> {

    Optional<PatrolCheckEntity> findByPatrolIdAndPointId(Long patrolId, Long pointId);

    boolean existsByPointId(Long pointId);

    /** Resumen por ronda: [patrolId, puntos revisados, anomalías] */
    @Query("""
            SELECT c.patrol.id, COUNT(c), SUM(CASE WHEN c.ok = false THEN 1 ELSE 0 END)
            FROM PatrolCheckEntity c WHERE c.patrol.id IN :patrolIds GROUP BY c.patrol.id
            """)
    List<Object[]> summarize(@Param("patrolIds") Collection<Long> patrolIds);
}
