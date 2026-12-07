package com.manuel.vigicontrol.fire;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Comprobación visual que hace seguridad (precinto, presión, accesible, señalizado...).
 * No sustituye a la revisión oficial de la empresa mantenedora.
 */
@Entity
@Table(name = "fire_checks")
@NoArgsConstructor
@Getter
@Setter
public class FireCheckEntity {

    public enum Result {
        OK, DEFICIENCIA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private FireEquipmentEntity equipment;

    @Column(nullable = false)
    private LocalDateTime checkedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "checked_by", nullable = false)
    private UserEntity checkedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Result result;

    @Column(length = 500)
    private String notes;
}
