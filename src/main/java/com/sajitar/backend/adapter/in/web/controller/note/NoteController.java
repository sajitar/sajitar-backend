package com.sajitar.backend.adapter.in.web.controller.note;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.sajitar.backend.adapter.in.web.contract.note.CreateNoteRequest;
import com.sajitar.backend.adapter.in.web.contract.note.NoteApi;
import com.sajitar.backend.adapter.in.web.contract.note.NotePageResponse;
import com.sajitar.backend.adapter.in.web.contract.note.NoteResponse;
import com.sajitar.backend.adapter.in.web.contract.note.PatchNoteRequest;
import com.sajitar.backend.adapter.in.web.contract.note.UpdateNoteRequest;
import com.sajitar.backend.application.command.note.CreateNoteCommand;
import com.sajitar.backend.application.command.note.DeleteNoteCommand;
import com.sajitar.backend.application.query.note.ListNotesQuery;
import com.sajitar.backend.application.usecase.note.CreateNoteUseCase;
import com.sajitar.backend.application.usecase.note.DeleteNoteUseCase;
import com.sajitar.backend.application.usecase.note.GetNoteUseCase;
import com.sajitar.backend.application.usecase.note.ListNotesUseCase;
import com.sajitar.backend.application.usecase.note.PatchNoteUseCase;
import com.sajitar.backend.application.usecase.note.UpdateNoteUseCase;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.token.Session;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
public class NoteController implements NoteApi {

    private final CreateNoteUseCase createNote;

    private final UpdateNoteUseCase updateNote;

    private final PatchNoteUseCase patchNote;

    private final DeleteNoteUseCase deleteNote;

    private final GetNoteUseCase getNote;

    private final ListNotesUseCase listNotes;

    @Override
    public ResponseEntity<NoteResponse> postNote(final Session session, final CreateNoteRequest request) {
        final var created = createNote.execute(new CreateNoteCommand(
                session.profileId(), Note.Type.parse(request.type()), request.content()));
        return ResponseEntity.ok(NoteResponse.from(created.note(), created.master()));
    }

    @Override
    public ResponseEntity<NoteResponse> putNote(
            final UUID id, final Session session, final UpdateNoteRequest request) {
        final var updated = updateNote.execute(request.toCommand(id), session.profileId());
        return ResponseEntity.ok(NoteResponse.from(updated.note(), updated.master()));
    }

    @Override
    public ResponseEntity<NoteResponse> patchNote(
            final UUID id, final Session session, final PatchNoteRequest request) {
        final var updated = patchNote.execute(request.toCommand(id), session.profileId());
        return ResponseEntity.ok(NoteResponse.from(updated.note(), updated.master()));
    }

    @Override
    public ResponseEntity<Void> deleteNote(final UUID id, final Session session) {
        deleteNote.execute(new DeleteNoteCommand(id), session.profileId());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<NoteResponse> getNote(final UUID id, final Session session) {
        return ResponseEntity.of(getNote.execute(id, session.profileId())
                .map(visible -> NoteResponse.from(visible.note(), visible.master())));
    }

    @Override
    public ResponseEntity<NotePageResponse> getNotes(
            final UUID profileId,
            final String type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        final var query = new ListNotesQuery(
                profileId,
                type == null ? null : Note.Type.parse(type),
                lastSeenId,
                limit,
                reverse);
        final var listed = listNotes.execute(query, session.profileId());
        return listed.page().isEmpty()
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(NotePageResponse.from(listed.page(), listed.master()));
    }

}
