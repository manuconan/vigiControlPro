package com.manuel.vigicontrol.asset;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Llave, juego de llaves o EPI (arnés, línea de vida, casco...) */
@Entity
@Table(name = "assets")
@NoArgsConstructor
@Getter
@Setter
public class AssetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código visible en la etiqueta o el gancho, p.ej. "L-012" o "ARN-03" */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AssetCategory category;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private StoreZone zone;

    /** Dónde se guarda: gancho del cuadro de llaves, taquilla... */
    @Column(length = 100)
    private String storageLocation;

    @Column(length = 60)
    private String serialNumber;

    /** Próxima revisión obligatoria (EPIs) */
    private LocalDate nextInspection;

    /** Fecha de caducidad del fabricante (EPIs) */
    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AssetStatus status;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public boolean isExpired(LocalDate today) {
        return expiryDate != null && expiryDate.isBefore(today);
    }

    public boolean isInspectionOverdue(LocalDate today) {
        return nextInspection != null && nextInspection.isBefore(today);
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
