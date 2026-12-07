package com.manuel.vigicontrol.patrol;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Una ronda de vigilancia hecha por un vigilante */
@Entity
@Table(name = "patrols")
@NoArgsConstructor
@Getter
@Setter
public class PatrolEntity {

    public enum Status {
        EN_CURSO,
        /** Se revisaron todos los puntos activos */
        COMPLETADA,
        /** Se terminó sin revisar algún punto */
        INCOMPLETA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "patrol", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("checkedAt ASC")
    private List<PatrolCheckEntity> checks = new ArrayList<>();
}
