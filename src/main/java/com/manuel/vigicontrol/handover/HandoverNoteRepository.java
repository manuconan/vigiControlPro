package com.manuel.vigicontrol.handover;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface HandoverNoteRepository extends JpaRepository<HandoverNoteEntity, Long>, JpaSpecificationExecutor<HandoverNoteEntity> {

    @Override
    @EntityGraph(attributePaths = "author")
    Page<HandoverNoteEntity> findAll(Specification<HandoverNoteEntity> spec, Pageable pageable);

    /** Anotaciones de otros que el usuario aún no ha leído */
    @Query("""
            SELECT COUNT(n) FROM HandoverNoteEntity n
            WHERE n.author.id <> :userId
              AND (:onlyImportant = false OR n.important = true)
              AND NOT EXISTS (SELECT r FROM HandoverReadEntity r WHERE r.note = n AND r.user.id = :userId)
            """)
    long countUnread(@Param("userId") Long userId, @Param("onlyImportant") boolean onlyImportant);

    /** Marca como leídas de golpe todas las anotaciones de otros */
    @Modifying
    @Query(value = """
            INSERT INTO handover_reads (note_id, user_id, read_at)
            SELECT n.id, :userId, LOCALTIMESTAMP FROM handover_notes n
            WHERE n.author_id <> :userId
              AND NOT EXISTS (SELECT 1 FROM handover_reads r WHERE r.note_id = n.id AND r.user_id = :userId)
            """, nativeQuery = true)
    int markAllRead(@Param("userId") Long userId);

    boolean existsByAuthorId(Long userId);
}
