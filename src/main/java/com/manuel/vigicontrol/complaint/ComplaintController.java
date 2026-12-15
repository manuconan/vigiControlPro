package com.manuel.vigicontrol.complaint;

import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.complaint.ComplaintDtos.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Casos de denuncias. Acceso SOLO para el ADMIN y los usuarios autorizados por él.
 * Borrar casos y fotos: solo ADMIN.
 */
@RestController
@RequestMapping("/complaint-cases")
@RequiredArgsConstructor
@PreAuthorize("@complaintAccess.allowed()")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Casos de denuncias (acceso restringido)")
public class ComplaintController {

    private final ComplaintService service;

    @GetMapping
    public PageResponse<CaseSummary> search(
            @ParameterObject CaseFilter filter,
            @ParameterObject @PageableDefault(sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping("/{id}")
    public CaseDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<CaseDetail> create(@Valid @RequestBody CaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public CaseDetail update(@PathVariable Long id, @Valid @RequestBody CaseRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ fotos

    /** Subida con multipart/form-data, campo "file" */
    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ComplaintPhotoInfo> addPhoto(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addPhoto(id, file));
    }

    /**
     * Devuelve la imagen. No es un enlace público: hace falta el token igual que en el resto de la API.
     * no-store: que el navegador no la guarde en su caché del disco.
     */
    @GetMapping("/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@PathVariable Long id, @PathVariable Long photoId) {
        ComplaintPhotoEntity photo = service.getPhoto(id, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(photo.getData());
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deletePhoto(@PathVariable Long id, @PathVariable Long photoId) {
        service.deletePhoto(id, photoId);
        return ResponseEntity.noContent().build();
    }
}
