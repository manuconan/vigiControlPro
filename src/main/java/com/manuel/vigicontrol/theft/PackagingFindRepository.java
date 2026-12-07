package com.manuel.vigicontrol.theft;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;

public interface PackagingFindRepository extends JpaRepository<PackagingFindEntity, Long>, JpaSpecificationExecutor<PackagingFindEntity> {

    @Override
    @EntityGraph(attributePaths = "registeredBy")
    Page<PackagingFindEntity> findAll(Specification<PackagingFindEntity> spec, Pageable pageable);

    List<PackagingFindEntity> findByFoundAtGreaterThanEqual(LocalDateTime since);
}
