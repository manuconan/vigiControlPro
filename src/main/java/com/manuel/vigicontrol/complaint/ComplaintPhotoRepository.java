package com.manuel.vigicontrol.complaint;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ComplaintPhotoRepository extends JpaRepository<ComplaintPhotoEntity, Long> {

    /** Solo metadatos (sin los bytes): proyección con constructor */
    @Query("""
            select new com.manuel.vigicontrol.complaint.ComplaintPhotoInfo(
                   p.id, p.contentType, p.sizeBytes, p.uploadedBy.username, p.uploadedAt)
              from ComplaintPhotoEntity p
             where p.complaintCase.id = :caseId
             order by p.uploadedAt""")
    List<ComplaintPhotoInfo> findInfoByCaseId(@Param("caseId") Long caseId);

    long countByComplaintCaseId(Long caseId);

    Optional<ComplaintPhotoEntity> findByIdAndComplaintCaseId(Long id, Long caseId);
}
