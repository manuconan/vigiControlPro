package com.manuel.vigicontrol.theft;

import com.manuel.vigicontrol.incident.entity.IncidentEntity;
import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Hurto detectado: qué se intentó llevar, cuánto se recuperó y qué se hizo */
@Entity
@Table(name = "thefts")
@NoArgsConstructor
@Getter
@Setter
public class TheftEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone zone;

    /** Productos y cantidades */
    @Column(nullable = false, length = 500)
    private String products;

    /** Valor de lo recuperado (€) */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal recoveredValue;

    /** Valor de lo que no se recuperó (€) */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal lostValue;

    /** Hubo retención de la persona hasta la llegada de la policía */
    @Column(nullable = false)
    private boolean detained;

    @Column(nullable = false)
    private boolean policeNotified;

    @Column(length = 50)
    private String complaintNumber;

    @Column(length = 500)
    private String suspectDescription;

    /** Sección de los productos (null = no consta) */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TheftEnums.StoreSection section;

    // Perfil objetivo del autor (null = no consta)
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TheftEnums.SuspectSex suspectSex;

    @Enumerated(EnumType.STRING)
    @Column(name = "suspect_age", length = 20)
    private TheftEnums.AgeRange suspectAge;

    /** Cuántas personas actuaban juntas */
    private Integer suspectsCount;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TheftEnums.Method method;

    /** Ya conocido por hurtos anteriores */
    @Column(nullable = false)
    private boolean repeatOffender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id")
    private IncidentEntity incident;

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
