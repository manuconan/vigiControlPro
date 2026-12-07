package com.manuel.vigicontrol.shift.entity;

import com.manuel.vigicontrol.shared.enums.StoreZone;
import com.manuel.vigicontrol.shift.enums.ShiftStatus;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "shifts")
@NoArgsConstructor
@Setter
@Getter
public class ShiftEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String shiftType;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    /** Vigilante asignado al turno */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ShiftStatus status;

    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StoreZone zone;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
