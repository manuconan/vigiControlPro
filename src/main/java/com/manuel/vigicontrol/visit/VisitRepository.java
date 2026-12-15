package com.manuel.vigicontrol.visit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Set;

public interface VisitRepository extends JpaRepository<VisitEntity, Long>, JpaSpecificationExecutor<VisitEntity> {

    @Override
    @EntityGraph(attributePaths = {"registeredBy", "exitRegisteredBy"})
    Page<VisitEntity> findAll(Specification<VisitEntity> spec, Pageable pageable);

    long countByExitedAtIsNull();

    boolean existsByBadgeIgnoreCaseAndExitedAtIsNull(String badge);

    boolean existsByBadgeIgnoreCaseAndExitedAtIsNullAndIdNot(String badge, Long id);

    boolean existsByRegisteredByIdOrExitRegisteredById(Long registeredBy, Long exitRegisteredBy);

    boolean existsByWorkerId(Long workerId);

    /** ¿Esta persona tiene ya una entrada sin salida? */
    boolean existsByDocumentIgnoreCaseAndExitedAtIsNull(String document);

    /** Documentos de quien está dentro ahora (en mayúsculas) */
    @Query("select upper(v.document) from VisitEntity v where v.exitedAt is null")
    Set<String> findDocumentsInside();

    /**
     * Cierre automático: las entradas anteriores a "limit" que siguen abiertas
     * se marcan como salida no registrada. Una sola sentencia UPDATE.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update VisitEntity v
               set v.exitedAt = :now, v.autoClosed = true
             where v.exitedAt is null and v.enteredAt < :limit""")
    int closeForgotten(@Param("limit") LocalDateTime limit, @Param("now") LocalDateTime now);
}
