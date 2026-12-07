package com.manuel.vigicontrol.incident.repository;

import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.incident.enums.IncidentStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface IncidentRepository extends JpaRepository<IncidentEntity, Long>,
        JpaSpecificationExecutor<IncidentEntity> {

    /** Búsqueda con filtros; carga el usuario en la misma consulta (evita N+1) */
    @Override
    @EntityGraph(attributePaths = "user")
    Page<IncidentEntity> findAll(Specification<IncidentEntity> spec, Pageable pageable);

    boolean existsByUserId(Long userId);

    // --- Estadísticas del panel: cada fila es [clave, total] ---

    @Query("select i.status, count(i) from IncidentEntity i group by i.status")
    List<Object[]> countGroupedByStatus();

    @Query("select i.priority, count(i) from IncidentEntity i where i.status in :statuses group by i.priority")
    List<Object[]> countGroupedByPriority(@Param("statuses") Collection<IncidentStatus> statuses);

    @Query("""
            select i.zone, count(i) from IncidentEntity i
            where i.createdAt >= :from
            group by i.zone
            order by count(i) desc, i.zone""")
    List<Object[]> countGroupedByZoneSince(@Param("from") LocalDateTime from);

    @Query("""
            select cast(i.createdAt as LocalDate), count(i) from IncidentEntity i
            where i.createdAt >= :from
            group by cast(i.createdAt as LocalDate)""")
    List<Object[]> countGroupedByDaySince(@Param("from") LocalDateTime from);
}
