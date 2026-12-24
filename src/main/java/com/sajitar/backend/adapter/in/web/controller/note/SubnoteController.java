package com.sajitar.backend.adapter.in.web.controller.note;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.sajitar.backend.adapter.in.web.contract.note.CreateSubnoteRequest;
import com.sajitar.backend.adapter.in.web.contract.note.PatchSubnoteRequest;
import com.sajitar.backend.adapter.in.web.contract.note.SubnoteApi;
import com.sajitar.backend.adapter.in.web.contract.note.SubnotePageResponse;
import com.sajitar.backend.adapter.in.web.contract.note.SubnoteResponse;
import com.sajitar.backend.adapter.in.web.contract.note.UpdateSubnoteRequest;
import com.sajitar.backend.application.command.note.CreateSubnoteCommand;
import com.sajitar.backend.application.command.note.DeleteSubnoteCommand;
import com.sajitar.backend.application.query.note.ListSubnotesQuery;
import com.sajitar.backend.application.usecase.note.CreateSubnoteUseCase;
import com.sajitar.backend.application.usecase.note.DeleteSubnoteUseCase;
import com.sajitar.backend.application.usecase.note.GetSubnoteUseCase;
import com.sajitar.backend.application.usecase.note.ListSubnotesUseCase;
import com.sajitar.backend.application.usecase.note.PatchSubnoteUseCase;
import com.sajitar.backend.application.usecase.note.UpdateSubnoteUseCase;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.token.Session;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
public class SubnoteController implements SubnoteApi {

    private final CreateSubnoteUseCase createSubnote;

    private final UpdateSubnoteUseCase updateSubnote;

    private final PatchSubnoteUseCase patchSubnote;

    private final DeleteSubnoteUseCase deleteSubnote;

    private final GetSubnoteUseCase getSubnote;

    private final ListSubnotesUseCase listSubnotes;

    @Override
    public ResponseEntity<SubnoteResponse> postSubnote(
            final UUID noteId, final Session session, final CreateSubnoteRequest request) {
        final var created = createSubnote.execute(new CreateSubnoteCommand(
                session.profileId(), noteId, Note.Type.parse(request.type()), request.content()));
        return ResponseEntity.ok(SubnoteResponse.from(created.note(), created.master()));
    }

    @Override
    public ResponseEntity<SubnoteResponse> putSubnote(
            final UUID id, final Session session, final UpdateSubnoteRequest request) {
        final var updated = updateSubnote.execute(request.toCommand(id), session.profileId());
        return ResponseEntity.ok(SubnoteResponse.from(updated.note(), updated.master()));
    }

    @Override
    public ResponseEntity<SubnoteResponse> patchSubnote(
            final UUID id, final Session session, final PatchSubnoteRequest request) {
        final var updated = patchSubnote.execute(request.toCommand(id), session.profileId());
        return ResponseEntity.ok(SubnoteResponse.from(updated.note(), updated.master()));
    }

    @Override
    public ResponseEntity<Void> deleteSubnote(final UUID id, final Session session) {
        deleteSubnote.execute(new DeleteSubnoteCommand(id), session.profileId());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<SubnoteResponse> getSubnote(final UUID id, final Session session) {
        return ResponseEntity.of(getSubnote.execute(id, session.profileId())
                .map(visible -> SubnoteResponse.from(visible.note(), visible.master())));
    }

    @Override
    public ResponseEntity<SubnotePageResponse> getSubnotes(
            final UUID noteId,
            final UUID profileId,
            final String type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        final var query = new ListSubnotesQuery(
                noteId,
                profileId,
                type == null ? null : Note.Type.parse(type),
                lastSeenId,
                limit,
                reverse);
        final var listed = listSubnotes.execute(query, session.profileId());
        return listed.page().isEmpty()
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(SubnotePageResponse.from(listed.page(), listed.master()));
    }

}
