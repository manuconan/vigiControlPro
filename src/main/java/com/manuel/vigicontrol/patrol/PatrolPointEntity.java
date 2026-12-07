package com.manuel.vigicontrol.patrol;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Punto que hay que revisar en cada ronda (muelle de carga, salidas de emergencia, cuarto de cuadros...) */
@Entity
@Table(name = "patrol_points")
@NoArgsConstructor
@Getter
@Setter
public class PatrolPointEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone zone;

    /** Qué hay que comprobar: "puerta cerrada y sin obstáculos", "alarma conectada"... */
    @Column(length = 255)
    private String instructions;

    /** Orden del recorrido */
    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private boolean active;
}
