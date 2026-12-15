package com.manuel.vigicontrol.complaint;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ComplaintCaseRepository extends JpaRepository<ComplaintCaseEntity, Long>,
        JpaSpecificationExecutor<ComplaintCaseEntity> {

    @Override
    @EntityGraph(attributePaths = {"registeredBy"})
    Page<ComplaintCaseEntity> findAll(Specification<ComplaintCaseEntity> spec, Pageable pageable);

    boolean existsByCaseNumberIgnoreCase(String caseNumber);

    boolean existsByCaseNumberIgnoreCaseAndIdNot(String caseNumber, Long id);

    /** Otros casos con el mismo documento: pista de reincidencia */
    long countBySuspectDocumentAndIdNot(String suspectDocument, Long id);

    long countBySuspectDocument(String suspectDocument);
}
