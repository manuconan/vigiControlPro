package com.manuel.vigicontrol.maintenance;

import com.manuel.vigicontrol.maintenance.MaintenanceDtos.Recipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface MaintenanceRequestRepository
        extends JpaRepository<MaintenanceRequestEntity, Long>, JpaSpecificationExecutor<MaintenanceRequestEntity> {

    @Override
    @EntityGraph(attributePaths = {"sentBy", "incident"})
    Page<MaintenanceRequestEntity> findAll(Specification<MaintenanceRequestEntity> spec, Pageable pageable);

    long countByStatusIn(Collection<MaintenanceRequestEntity.Status> statuses);

    boolean existsBySentById(Long userId);

    /** Destinatarios usados antes, para autocompletar */
    @Query("""
            SELECT DISTINCT new com.manuel.vigicontrol.maintenance.MaintenanceDtos$Recipient(m.recipient, m.recipientEmail)
            FROM MaintenanceRequestEntity m
            ORDER BY m.recipient
            """)
    List<Recipient> findRecipients();
}
