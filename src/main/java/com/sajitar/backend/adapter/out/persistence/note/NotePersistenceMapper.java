package com.sajitar.backend.adapter.out.persistence.note;

import com.sajitar.backend.domain.model.note.Note;

import lombok.experimental.UtilityClass;

@UtilityClass
final class NotePersistenceMapper {

    static Note toDomain(final NoteJpaEntity entity) {
        return new Note(
                entity.getId(),
                entity.getProfileId(),
                entity.getNoteId(),
                entity.getType(),
                entity.getContent(),
                entity.isEdited(),
                entity.isHide());
    }

    static NoteJpaEntity toEntity(final Note note) {
        return NoteJpaEntity.builder()
                .id(note.id())
                .profileId(note.profileId())
                .noteId(note.noteId())
                .type(note.type())
                .content(note.content())
                .edited(note.edited())
                .hide(note.hide())
                .build();
    }

}
