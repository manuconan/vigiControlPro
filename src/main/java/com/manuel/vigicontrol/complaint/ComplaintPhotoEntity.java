package com.manuel.vigicontrol.complaint;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Foto de un caso. Los bytes van en la base de datos (columna bytea).
 * Para listar las fotos NO se carga esta entidad (traería los bytes de todas):
 * se usa una proyección con solo los metadatos (ver ComplaintPhotoRepository).
 */
@Entity
@Table(name = "complaint_photos")
@NoArgsConstructor
@Getter
@Setter
public class ComplaintPhotoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private ComplaintCaseEntity complaintCase;

    @Column(nullable = false, length = 30)
    private String contentType;

    @Column(nullable = false)
    private int sizeBytes;

    @Column(nullable = false)
    private byte[] data;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private UserEntity uploadedBy;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;
}
