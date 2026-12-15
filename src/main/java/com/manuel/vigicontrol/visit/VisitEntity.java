package com.manuel.vigicontrol.visit;

import com.manuel.vigicontrol.contractor.ContractorWorkerEntity;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Entrada y salida de una persona ajena a la plantilla: contratas, transportistas, visitas */
@Entity
@Table(name = "visits")
@NoArgsConstructor
@Getter
@Setter
public class VisitEntity {

    public enum VisitorType {
        CONTRATA, TRANSPORTISTA, VISITA, OTRO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String visitorName;

    /** DNI / NIE / pasaporte */
    @Column(nullable = false, length = 30)
    private String document;

    @Column(length = 100)
    private String company;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VisitorType visitorType;

    @Column(nullable = false, length = 255)
    private String reason;

    /** A quién visita o qué departamento le recibe */
    @Column(length = 100)
    private String host;

    /** Tarjeta o acreditación entregada */
    @Column(length = 30)
    private String badge;

    @Column(length = 20)
    private String vehiclePlate;

    @Column(nullable = false)
    private LocalDateTime enteredAt;

    private LocalDateTime exitedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by", nullable = false)
    private UserEntity registeredBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exit_registered_by")
    private UserEntity exitRegisteredBy;

    @Column(length = 500)
    private String notes;

    /** Trabajador del fichero de contratas (si se eligió de la lista) */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id")
    private ContractorWorkerEntity worker;

    /**
     * La cerró el sistema al cambiar de día porque nadie registró la salida.
     * En ese caso exitedAt es la hora del cierre, no la hora real de salida.
     */
    @Column(nullable = false)
    private boolean autoClosed;

    public boolean isInside() {
        return exitedAt == null;
    }
}
