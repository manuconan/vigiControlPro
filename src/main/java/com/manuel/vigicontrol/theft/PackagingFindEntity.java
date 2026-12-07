package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Envoltorio, blíster o caja vacía encontrada en tienda: indica un hurto que no se vio.
 * Sirve para saber qué secciones sufren más y en qué sitios se esconden los envoltorios.
 */
@Entity
@Table(name = "packaging_finds")
@NoArgsConstructor
@Getter
@Setter
public class PackagingFindEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime foundAt;

    /** Zona donde apareció */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone zone;

    /** Sitio concreto: "pasillo 12, detrás de los botes de pintura" */
    @Column(nullable = false, length = 150)
    private String location;

    /** Sección a la que pertenece el producto robado */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TheftEnums.StoreSection section;

    @Column(nullable = false, length = 200)
    private String product;

    @Column(nullable = false)
    private int quantity;

    @Column(precision = 10, scale = 2)
    private BigDecimal estimatedValue;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by", nullable = false)
    private UserEntity registeredBy;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
