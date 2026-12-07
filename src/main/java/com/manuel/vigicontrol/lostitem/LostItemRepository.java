package com.manuel.vigicontrol.lostitem;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;

public interface LostItemRepository extends JpaRepository<LostItemEntity, Long>, JpaSpecificationExecutor<LostItemEntity> {

    @Override
    @EntityGraph(attributePaths = {"registeredBy", "resolvedBy"})
    Page<LostItemEntity> findAll(Specification<LostItemEntity> spec, Pageable pageable);

    long countByStatus(LostItemEntity.Status status);

    long countByStatusAndFoundAtBefore(LostItemEntity.Status status, LocalDateTime before);

    boolean existsByRegisteredByIdOrResolvedById(Long registeredBy, Long resolvedBy);
}
