package com.manuel.vigicontrol.patrol;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PatrolRepository extends JpaRepository<PatrolEntity, Long>, JpaSpecificationExecutor<PatrolEntity> {

    @Override
    @EntityGraph(attributePaths = "user")
    Page<PatrolEntity> findAll(Specification<PatrolEntity> spec, Pageable pageable);

    Optional<PatrolEntity> findFirstByUserIdAndStatus(Long userId, PatrolEntity.Status status);

    long countByStatus(PatrolEntity.Status status);

    boolean existsByUserId(Long userId);

    /** Fin de la última ronda terminada (para avisar si hace mucho que no se hace ninguna) */
    @Query("SELECT MAX(p.finishedAt) FROM PatrolEntity p WHERE p.finishedAt IS NOT NULL")
    LocalDateTime findLastFinishedAt();
}
