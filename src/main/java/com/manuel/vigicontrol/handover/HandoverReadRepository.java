package com.manuel.vigicontrol.handover;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface HandoverReadRepository extends JpaRepository<HandoverReadEntity, HandoverReadEntity.Key> {

    /** Lecturas de las anotaciones de una página, con su usuario, en una sola consulta */
    @EntityGraph(attributePaths = "user")
    @Query("SELECT r FROM HandoverReadEntity r WHERE r.note.id IN :noteIds ORDER BY r.readAt")
    List<HandoverReadEntity> findByNoteIds(@Param("noteIds") Collection<Long> noteIds);

    boolean existsByNoteIdAndUserId(Long noteId, Long userId);
}
