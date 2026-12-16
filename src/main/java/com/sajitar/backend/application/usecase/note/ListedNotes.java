package com.sajitar.backend.application.usecase.note;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.note.Note;

public record ListedNotes(Page<Note> page, boolean master) {

}
