package com.manuel.vigicontrol.maintenance;

import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de un correo/aviso enviado a mantenimiento: de qué tema, a quién y cuándo,
 * y su seguimiento hasta que lo resuelven.
 */
@Entity
@Table(name = "maintenance_requests")
@NoArgsConstructor
@Getter
@Setter
public class MaintenanceRequestEntity {

    public enum Status {
        PENDIENTE, EN_PROCESO, RESUELTO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tema / asunto del correo */
    @Column(nullable = false, length = 150)
    private String subject;

    /** A quién se envió (persona, empresa o departamento) */
    @Column(nullable = false, length = 100)
    private String recipient;

    @Column(length = 150)
    private String recipientEmail;

    @Column(length = 2000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private StoreZone zone;

    /** Incidencia que lo originó (opcional) */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id")
    private IncidentEntity incident;

    @Column(nullable = false)
    private LocalDateTime sentAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sent_by", nullable = false)
    private UserEntity sentBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    private LocalDateTime resolvedAt;

    /** Respuesta de mantenimiento o seguimiento */
    @Column(length = 500)
    private String responseNotes;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }
}
