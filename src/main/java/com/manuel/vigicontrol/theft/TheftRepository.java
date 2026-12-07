package com.manuel.vigicontrol.theft;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TheftRepository extends JpaRepository<TheftEntity, Long>, JpaSpecificationExecutor<TheftEntity> {

    @Override
    @EntityGraph(attributePaths = {"registeredBy", "incident"})
    Page<TheftEntity> findAll(Specification<TheftEntity> spec, Pageable pageable);

    boolean existsByRegisteredById(Long userId);

    /** Para el análisis (una tienda registra cientos al año: se agregan en memoria) */
    List<TheftEntity> findByOccurredAtGreaterThanEqual(LocalDateTime since);

    /** [número de hurtos, retenciones, valor recuperado, valor perdido] desde una fecha */
    @Query("""
            SELECT COUNT(t),
                   COALESCE(SUM(CASE WHEN t.detained = true THEN 1 ELSE 0 END), 0),
                   COALESCE(SUM(t.recoveredValue), 0),
                   COALESCE(SUM(t.lostValue), 0)
            FROM TheftEntity t WHERE t.occurredAt >= :since
            """)
    List<Object[]> totalsSince(@Param("since") LocalDateTime since);

    @Query("""
            SELECT t.zone, COUNT(t), COALESCE(SUM(t.recoveredValue + t.lostValue), 0)
            FROM TheftEntity t WHERE t.occurredAt >= :since
            GROUP BY t.zone ORDER BY COUNT(t) DESC
            """)
    List<Object[]> byZoneSince(@Param("since") LocalDateTime since);
}
