package com.manuel.vigicontrol.patrol;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Punto revisado durante una ronda: si está todo bien o hay una anomalía */
@Entity
@Table(name = "patrol_checks")
@NoArgsConstructor
@Getter
@Setter
public class PatrolCheckEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patrol_id", nullable = false)
    private PatrolEntity patrol;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "point_id", nullable = false)
    private PatrolPointEntity point;

    @Column(nullable = false)
    private LocalDateTime checkedAt;

    /** false = anomalía */
    @Column(nullable = false)
    private boolean ok;

    @Column(length = 255)
    private String notes;
}
