package com.manuel.vigicontrol.lostitem;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Objeto encontrado en la tienda y su destino final */
@Entity
@Table(name = "lost_items")
@NoArgsConstructor
@Getter
@Setter
public class LostItemEntity {

    public enum Category {
        CARTERA_DOCUMENTACION, LLAVES, ELECTRONICA, ROPA_ACCESORIOS, JOYAS, DINERO, BOLSO_MOCHILA, HERRAMIENTA, OTRO
    }

    /**
     * EN_CUSTODIA mientras lo guarda seguridad. Después: ENTREGADO a su dueño,
     * ENVIADO_AYUNTAMIENTO (oficina de objetos perdidos) o DESECHADO (perecedero, sin valor...).
     */
    public enum Status {
        EN_CUSTODIA, ENTREGADO, ENVIADO_AYUNTAMIENTO, DESECHADO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    @Column(nullable = false)
    private LocalDateTime foundAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone foundZone;

    /** Quién lo encontró (cliente, empleado...) */
    @Column(length = 100)
    private String foundBy;

    /** Dónde se guarda: caja fuerte, armario de seguridad... */
    @Column(length = 100)
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by", nullable = false)
    private UserEntity registeredBy;

    private LocalDateTime resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private UserEntity resolvedBy;

    @Column(length = 100)
    private String ownerName;

    @Column(length = 30)
    private String ownerDocument;

    @Column(length = 30)
    private String ownerPhone;

    @Column(length = 500)
    private String resolutionNotes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
