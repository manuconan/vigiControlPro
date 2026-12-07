package com.manuel.vigicontrol.intervention.repository;

import com.manuel.vigicontrol.intervention.entity.InterventionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InterventionRepository extends JpaRepository<InterventionEntity, Long>,
        JpaSpecificationExecutor<InterventionEntity> {

    @Override
    @EntityGraph(attributePaths = {"user", "incident"})
    Page<InterventionEntity> findAll(Specification<InterventionEntity> spec, Pageable pageable);

    boolean existsByIncidentId(Long incidentId);

    boolean existsByUserId(Long userId);
}
