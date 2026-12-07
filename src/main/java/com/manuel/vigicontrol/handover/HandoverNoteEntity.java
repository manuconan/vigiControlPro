package com.manuel.vigicontrol.handover;

import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Anotación del libro de relevo: lo que el turno saliente deja dicho al entrante */
@Entity
@Table(name = "handover_notes")
@NoArgsConstructor
@Getter
@Setter
public class HandoverNoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserEntity author;

    @Column(nullable = false, length = 2000)
    private String content;

    /** Se resalta y aparece en los avisos del panel hasta que se lee */
    @Column(nullable = false)
    private boolean important;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "note", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("readAt ASC")
    private List<HandoverReadEntity> reads = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
