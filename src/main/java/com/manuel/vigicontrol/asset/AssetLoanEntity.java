package com.manuel.vigicontrol.asset;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entrega de una llave o un EPI a una persona (empleado, contrata...) y su devolución.
 * Mientras returnedAt es null el préstamo está abierto.
 */
@Entity
@Table(name = "asset_loans")
@NoArgsConstructor
@Getter
@Setter
public class AssetLoanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private AssetEntity asset;

    /** Quién se lo lleva (no tiene por qué ser usuario de la aplicación) */
    @Column(nullable = false, length = 100)
    private String holderName;

    @Column(length = 100)
    private String holderCompany;

    @Column(length = 30)
    private String holderDocument;

    @Column(length = 255)
    private String reason;

    /** Vigilante que lo entrega */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivered_by", nullable = false)
    private UserEntity deliveredBy;

    @Column(nullable = false)
    private LocalDateTime deliveredAt;

    /** Hora a la que debe devolverse (opcional) */
    private LocalDateTime dueAt;

    private LocalDateTime returnedAt;

    /** Vigilante que lo recoge */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "received_by")
    private UserEntity receivedBy;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ReturnCondition returnCondition;

    @Column(length = 500)
    private String notes;

    public boolean isOpen() {
        return returnedAt == null;
    }

    public boolean isOverdue(LocalDateTime now) {
        return isOpen() && dueAt != null && dueAt.isBefore(now);
    }
}
