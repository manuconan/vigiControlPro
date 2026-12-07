package com.manuel.vigicontrol.handover;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/** "Leído por": quién ha leído cada anotación y cuándo */
@Entity
@Table(name = "handover_reads")
@IdClass(HandoverReadEntity.Key.class)
@NoArgsConstructor
@Getter
@Setter
public class HandoverReadEntity {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "note_id", nullable = false)
    private HandoverNoteEntity note;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false)
    private LocalDateTime readAt;

    public HandoverReadEntity(HandoverNoteEntity note, UserEntity user) {
        this.note = note;
        this.user = user;
        this.readAt = LocalDateTime.now();
    }

    /** Clave compuesta (nota, usuario) */
    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long note;
        private Long user;
    }
}
