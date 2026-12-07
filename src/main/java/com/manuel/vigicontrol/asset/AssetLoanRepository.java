package com.manuel.vigicontrol.asset;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface AssetLoanRepository extends JpaRepository<AssetLoanEntity, Long>, JpaSpecificationExecutor<AssetLoanEntity> {

    @Override
    @EntityGraph(attributePaths = {"asset", "deliveredBy", "receivedBy"})
    Page<AssetLoanEntity> findAll(Specification<AssetLoanEntity> spec, Pageable pageable);

    /** Préstamos abiertos de varios objetos a la vez (para los listados) */
    @EntityGraph(attributePaths = {"asset", "deliveredBy"})
    List<AssetLoanEntity> findByAssetIdInAndReturnedAtIsNull(Collection<Long> assetIds);

    boolean existsByAssetId(Long assetId);

    boolean existsByDeliveredByIdOrReceivedById(Long deliveredBy, Long receivedBy);

    @Query("""
            SELECT COUNT(l) FROM AssetLoanEntity l
            WHERE l.returnedAt IS NULL AND l.dueAt < :now AND l.asset.category IN :categories
            """)
    long countOverdue(@Param("categories") Collection<AssetCategory> categories, @Param("now") LocalDateTime now);
}
