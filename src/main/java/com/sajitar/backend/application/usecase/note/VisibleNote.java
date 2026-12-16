package com.sajitar.backend.application.usecase.note;

import com.sajitar.backend.domain.model.note.Note;

public record VisibleNote(Note note, boolean master) {

}
