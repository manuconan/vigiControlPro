package com.manuel.vigicontrol.contractor;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Trabajador habitual de una contrata (limpieza, mantenimiento, cafetería...).
 * Se da de alta una vez y después se elige al registrar su entrada.
 */
@Entity
@Table(name = "contractor_workers")
@NoArgsConstructor
@Getter
@Setter
public class ContractorWorkerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    /** DNI / NIE, siempre en mayúsculas y sin espacios ni puntos */
    @Column(nullable = false, unique = true, length = 30)
    private String document;

    @Column(nullable = false, length = 100)
    private String company;

    /** Los que dejan de venir se desactivan (no se borran si tienen visitas) */
    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
