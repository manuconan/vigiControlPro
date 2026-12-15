package com.manuel.vigicontrol.complaint;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Caso de denuncia: datos sensibles, solo para usuarios autorizados (ver ComplaintAccess) */
@Entity
@Table(name = "complaint_cases")
@NoArgsConstructor
@Getter
@Setter
public class ComplaintCaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número de caso / atestado */
    @Column(nullable = false, unique = true, length = 50)
    private String caseNumber;

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    /** Lo que se denuncia */
    @Column(nullable = false, length = 2000)
    private String facts;

    /** Importe de lo denunciado. BigDecimal, nunca double, para dinero */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private boolean repeatOffender;

    @Column(length = 100)
    private String suspectName;

    @Column(length = 30)
    private String suspectDocument;

    @Column(length = 1000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by", nullable = false)
    private UserEntity registeredBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
