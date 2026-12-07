package com.manuel.vigicontrol.fire;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Medio de protección contra incendios: extintor, BIE, salida o puerta de emergencia... */
@Entity
@Table(name = "fire_equipment")
@NoArgsConstructor
@Getter
@Setter
public class FireEquipmentEntity {

    public enum Type {
        EXTINTOR, BIE, SALIDA_EMERGENCIA, PUERTA_CORTAFUEGOS, PULSADOR_ALARMA, DETECTOR, ALUMBRADO_EMERGENCIA, OTRO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número o código del equipo, p.ej. "EXT-014" */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;

    /** Ubicación exacta: "Pasillo 12, junto a la columna C4" */
    @Column(nullable = false, length = 150)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone zone;

    /** Próxima revisión oficial de la empresa mantenedora */
    private LocalDate nextReview;

    @Column(nullable = false)
    private boolean active;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
