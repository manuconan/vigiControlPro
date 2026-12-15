package com.manuel.vigicontrol.complaint;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.Documents;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.complaint.ComplaintDtos.*;
import com.manuel.vigicontrol.exception.BadRequestException;
import com.manuel.vigicontrol.exception.ConflictException;
import com.manuel.vigicontrol.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.manuel.vigicontrol.common.QueryUtils.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ComplaintService {

    private static final Set<String> SORT = Set.of("id", "caseNumber", "occurredAt", "amount", "repeatOffender");
    static final int MAX_PHOTOS = 10;
    static final int MAX_PHOTO_BYTES = 5 * 1024 * 1024;

    private final ComplaintCaseRepository repository;
    private final ComplaintPhotoRepository photoRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<CaseSummary> search(CaseFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        return PageResponse.of(repository.findAll(spec(filter), pageable), this::toSummary);
    }

    @Transactional(readOnly = true)
    public CaseDetail get(Long id) {
        return toDetail(find(id));
    }

    public CaseDetail create(CaseRequest request) {
        if (repository.existsByCaseNumberIgnoreCase(request.caseNumber().trim())) {
            throw new ConflictException("Ya existe el caso " + request.caseNumber().trim());
        }
        ComplaintCaseEntity c = new ComplaintCaseEntity();
        c.setRegisteredBy(currentUserProvider.getCurrentUser());
        c.setCreatedAt(LocalDateTime.now());
        apply(c, request);
        repository.save(c);
        log.info("Caso de denuncia {} registrado por {}", c.getCaseNumber(), c.getRegisteredBy().getUsername());
        return toDetail(c);
    }

    public CaseDetail update(Long id, CaseRequest request) {
        ComplaintCaseEntity c = find(id);
        if (repository.existsByCaseNumberIgnoreCaseAndIdNot(request.caseNumber().trim(), id)) {
            throw new ConflictException("Ya existe otro caso con el número " + request.caseNumber().trim());
        }
        apply(c, request);
        repository.save(c);
        return toDetail(c);
    }

    public void delete(Long id) {
        ComplaintCaseEntity c = find(id);
        repository.delete(c); // las fotos se borran en cascada (ON DELETE CASCADE)
        log.info("Caso de denuncia {} eliminado por {}", c.getCaseNumber(), currentUserProvider.getCurrentUser().getUsername());
    }

    // ------------------------------------------------------------------ fotos

    public ComplaintPhotoInfo addPhoto(Long caseId, MultipartFile file) {
        ComplaintCaseEntity c = find(caseId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No se ha recibido ninguna foto");
        }
        if (file.getSize() > MAX_PHOTO_BYTES) {
            throw new BadRequestException("La foto ocupa más de 5 MB");
        }
        if (photoRepository.countByComplaintCaseId(caseId) >= MAX_PHOTOS) {
            throw new ConflictException("Un caso admite como máximo " + MAX_PHOTOS + " fotos");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("No se ha podido leer la foto");
        }
        // No nos fiamos del tipo que dice el navegador: se mira el contenido real
        String contentType = ImageType.detect(data);
        if (contentType == null) {
            throw new BadRequestException("Solo se admiten fotos JPG, PNG o WEBP");
        }

        ComplaintPhotoEntity photo = new ComplaintPhotoEntity();
        photo.setComplaintCase(c);
        photo.setContentType(contentType);
        photo.setSizeBytes(data.length);
        photo.setData(data);
        photo.setUploadedBy(currentUserProvider.getCurrentUser());
        photo.setUploadedAt(LocalDateTime.now());
        photoRepository.save(photo);
        return new ComplaintPhotoInfo(photo.getId(), contentType, data.length,
                photo.getUploadedBy().getUsername(), photo.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public ComplaintPhotoEntity getPhoto(Long caseId, Long photoId) {
        return photoRepository.findByIdAndComplaintCaseId(photoId, caseId)
                .orElseThrow(() -> new NotFoundException("Foto no encontrada"));
    }

    public void deletePhoto(Long caseId, Long photoId) {
        photoRepository.delete(getPhoto(caseId, photoId));
    }

    // ------------------------------------------------------------------ privados

    private void apply(ComplaintCaseEntity c, CaseRequest r) {
        c.setCaseNumber(r.caseNumber().trim());
        c.setOccurredAt(r.occurredAt());
        c.setFacts(r.facts().trim());
        c.setAmount(r.amount());
        c.setRepeatOffender(r.repeatOffender());
        c.setSuspectName(trimToNull(r.suspectName()));
        String document = trimToNull(r.suspectDocument());
        c.setSuspectDocument(document == null ? null : Documents.normalize(document));
        c.setNotes(trimToNull(r.notes()));
        c.setUpdatedAt(LocalDateTime.now());
    }

    private Specification<ComplaintCaseEntity> spec(CaseFilter f) {
        List<Specification<ComplaintCaseEntity>> specs = new ArrayList<>();
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "caseNumber", "facts", "suspectName", "suspectDocument"));
        }
        if (f.repeatOffender() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("repeatOffender"), f.repeatOffender()));
        }
        specs.addAll(dayRange("occurredAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private CaseSummary toSummary(ComplaintCaseEntity c) {
        return new CaseSummary(c.getId(), c.getCaseNumber(), c.getOccurredAt(), c.getFacts(), c.getAmount(),
                c.isRepeatOffender(), c.getSuspectName(), c.getSuspectDocument(), c.getRegisteredBy().getUsername());
    }

    private CaseDetail toDetail(ComplaintCaseEntity c) {
        long previous = c.getSuspectDocument() == null ? 0
                : repository.countBySuspectDocumentAndIdNot(c.getSuspectDocument(), c.getId());
        return new CaseDetail(c.getId(), c.getCaseNumber(), c.getOccurredAt(), c.getFacts(), c.getAmount(),
                c.isRepeatOffender(), c.getSuspectName(), c.getSuspectDocument(), c.getNotes(),
                c.getRegisteredBy().getUsername(), c.getCreatedAt(), c.getUpdatedAt(), previous,
                photoRepository.findInfoByCaseId(c.getId()));
    }

    private ComplaintCaseEntity find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Caso no encontrado"));
    }
}
