package com.manuel.vigicontrol.visit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VisitRepository extends JpaRepository<VisitEntity, Long>, JpaSpecificationExecutor<VisitEntity> {

    @Override
    @EntityGraph(attributePaths = {"registeredBy", "exitRegisteredBy"})
    Page<VisitEntity> findAll(Specification<VisitEntity> spec, Pageable pageable);

    long countByExitedAtIsNull();

    boolean existsByBadgeIgnoreCaseAndExitedAtIsNull(String badge);

    boolean existsByBadgeIgnoreCaseAndExitedAtIsNullAndIdNot(String badge, Long id);

    boolean existsByRegisteredByIdOrExitRegisteredById(Long registeredBy, Long exitRegisteredBy);
}
