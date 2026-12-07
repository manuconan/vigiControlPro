package com.manuel.vigicontrol.handover;

import com.manuel.vigicontrol.common.CurrentUserProvider;
import com.manuel.vigicontrol.common.PageResponse;
import com.manuel.vigicontrol.common.QueryUtils;
import com.manuel.vigicontrol.exception.NotFoundException;
import com.manuel.vigicontrol.handover.HandoverDtos.*;
import com.manuel.vigicontrol.user.entity.UserEntity;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.manuel.vigicontrol.common.QueryUtils.*;

/** Libro de relevo: novedades entre turnos con confirmación de lectura */
@Service
@RequiredArgsConstructor
@Transactional
public class HandoverService {

    private static final Set<String> SORT = Set.of("id", "createdAt", "important");

    private final HandoverNoteRepository noteRepository;
    private final HandoverReadRepository readRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public PageResponse<NoteResponse> search(NoteFilter filter, Pageable pageable) {
        QueryUtils.checkSort(pageable, SORT);
        QueryUtils.checkDateRange(filter.from(), filter.to());
        UserEntity me = currentUserProvider.getCurrentUser();

        Page<HandoverNoteEntity> page = noteRepository.findAll(spec(filter, me.getId()), pageable);
        Map<Long, List<HandoverReadEntity>> reads = page.isEmpty() ? Map.of() : readRepository
                .findByNoteIds(page.getContent().stream().map(HandoverNoteEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(r -> r.getNote().getId()));

        return PageResponse.of(page, n -> toResponse(n, reads.getOrDefault(n.getId(), List.of()), me));
    }

    public NoteResponse create(NoteRequest request) {
        UserEntity me = currentUserProvider.getCurrentUser();
        HandoverNoteEntity note = new HandoverNoteEntity();
        note.setAuthor(me);
        note.setContent(request.content().trim());
        note.setImportant(request.important());
        noteRepository.save(note);
        return toResponse(note, List.of(), me);
    }

    /** "Leído": las propias no hace falta marcarlas */
    public void markRead(Long id) {
        UserEntity me = currentUserProvider.getCurrentUser();
        HandoverNoteEntity note = find(id);
        if (note.getAuthor().getId().equals(me.getId()) || readRepository.existsByNoteIdAndUserId(id, me.getId())) {
            return;
        }
        readRepository.save(new HandoverReadEntity(note, me));
    }

    public int markAllRead() {
        return noteRepository.markAllRead(currentUserProvider.getCurrentUser().getId());
    }

    /** La borra su autor, o un supervisor/administrador */
    public void delete(Long id) {
        UserEntity me = currentUserProvider.getCurrentUser();
        HandoverNoteEntity note = find(id);
        if (!note.getAuthor().getId().equals(me.getId()) && !currentUserProvider.isManager(me)) {
            throw new AccessDeniedException("Solo puedes borrar tus propias anotaciones");
        }
        noteRepository.delete(note);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId, boolean onlyImportant) {
        return noteRepository.countUnread(userId, onlyImportant);
    }

    private Specification<HandoverNoteEntity> spec(NoteFilter f, Long myId) {
        List<Specification<HandoverNoteEntity>> specs = new ArrayList<>();
        if (Boolean.TRUE.equals(f.unread())) {
            specs.add((root, query, cb) -> {
                Subquery<Long> read = query.subquery(Long.class);
                var r = read.from(HandoverReadEntity.class);
                read.select(cb.literal(1L)).where(cb.equal(r.get("note"), root), cb.equal(r.get("user").get("id"), myId));
                return cb.and(cb.notEqual(root.get("author").get("id"), myId), cb.not(cb.exists(read)));
            });
        }
        if (f.important() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("important"), f.important()));
        }
        if (hasText(f.q())) {
            specs.add(textSearch(f.q(), "content"));
        }
        specs.addAll(dayRange("createdAt", f.from(), f.to()));
        return Specification.allOf(specs);
    }

    private NoteResponse toResponse(HandoverNoteEntity n, List<HandoverReadEntity> reads, UserEntity me) {
        boolean mine = n.getAuthor().getId().equals(me.getId());
        List<Reader> readers = reads.stream().map(r -> new Reader(r.getUser().getUsername(), r.getReadAt())).toList();
        boolean readByMe = mine || reads.stream().anyMatch(r -> r.getUser().getId().equals(me.getId()));
        return new NoteResponse(n.getId(), n.getAuthor().getUsername(), n.getContent(), n.isImportant(),
                n.getCreatedAt(), mine, readByMe, readers);
    }

    private HandoverNoteEntity find(Long id) {
        return noteRepository.findById(id).orElseThrow(() -> new NotFoundException("Anotación no encontrada"));
    }
}
