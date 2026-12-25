package com.sajitar.backend.adapter.in.web.contract.note;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.sajitar.backend.adapter.in.web.Routes;
import com.sajitar.backend.adapter.in.web.contract.ValidationErrorResponse;
import com.sajitar.backend.domain.model.token.Session;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Notes", description = "Operações de criação, atualização, exclusão e consulta de notas raiz de um perfil.")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping(value = Routes.NOTE, produces = { APPLICATION_JSON_VALUE })
public interface NoteApi {

    @Operation(
            summary = "Criar nota",
            description = "Cria uma nota raiz no perfil da sessão. Corpo: type e content. hide e edited extras são ignorados. READER grava hide verdadeiro. MASTER e WRITER gravam hide falso. O POST grava edited falso. Quem inclui MASTER recebe hide na resposta.")
    @ApiResponse(
            responseCode = "200",
            description = "Nota criada com sucesso",
            content = @Content(schema = @Schema(implementation = NoteResponse.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Corpo inválido (validação de domínio ou tipo desconhecido)",
            content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Perfil da sessão ausente",
            content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class)))
    @PostMapping
    ResponseEntity<NoteResponse> postNote(
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody CreateNoteRequest request);

    @Operation(
            summary = "Atualizar nota",
            description = """
                    Substitui type e content. A validação do corpo corre antes da leitura. \
                    Nota ausente, invisível ou subnota responde 404 sem corpo. \
                    Nota visível de outro autor responde 403 {id}, inclusive MASTER. \
                    O PUT preserva hide. A mudança real marca edited. \
                    Sem mudança real o servidor não grava. \
                    O identificador vem exclusivamente da URL.""")
    @ApiResponse(
            responseCode = "200",
            description = "Nota atualizada com sucesso",
            content = @Content(schema = @Schema(implementation = NoteResponse.class)))
    @ApiResponse(responseCode = "404", description = "Nota ausente, invisível ou subnota")
    @NoteWriteErrorResponses
    @PutMapping("/{id}")
    ResponseEntity<NoteResponse> putNote(
            @Parameter(description = "Identificador da nota", example = "019c3000-a111-7000-8000-111111111111")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody UpdateNoteRequest request);

    @Operation(
            summary = "Atualizar nota parcialmente",
            description = """
                    Atualiza type e/ou content. A validação do corpo corre antes da leitura. \
                    Campo omitido permanece inalterado. content nulo ou em branco retorna 400. \
                    Nota ausente, invisível ou subnota responde 404 sem corpo. \
                    Nota visível de outro autor responde 403 {id}, inclusive MASTER. \
                    O PATCH preserva hide. A mudança real marca edited. \
                    Sem mudança real o servidor não grava. \
                    O identificador vem exclusivamente da URL.""")
    @ApiResponse(
            responseCode = "200",
            description = "Nota atualizada com sucesso",
            content = @Content(schema = @Schema(implementation = NoteResponse.class)))
    @ApiResponse(responseCode = "404", description = "Nota ausente, invisível ou subnota")
    @NoteWriteErrorResponses
    @PatchMapping("/{id}")
    ResponseEntity<NoteResponse> patchNote(
            @Parameter(description = "Identificador da nota", example = "019c3000-a111-7000-8000-111111111111")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody PatchNoteRequest request);

    @Operation(
            summary = "Excluir nota",
            description = """
                    Remove a nota raiz visível. O autor e quem inclui MASTER excluem a nota. \
                    A exclusão apaga as subnotas dela. \
                    Nota ausente, invisível ou subnota responde 404 sem corpo. \
                    Nota visível de outro autor responde 403 {id} quando o perfil da sessão não inclui MASTER.""")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Nota excluída com sucesso"),
            @ApiResponse(responseCode = "400", description = "Id na URL não é um UUID válido"),
            @ApiResponse(responseCode = "403", description = "A nota é visível, o perfil da sessão não é o autor e não inclui MASTER",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Nota ausente, invisível ou subnota")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteNote(
            @Parameter(description = "Identificador da nota", example = "019c3000-a111-7000-8000-111111111111")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Obter nota por id",
            description = """
                    Retorna a nota raiz visível ao perfil da sessão. \
                    Quem inclui MASTER recebe hide. Quem não inclui MASTER omite hide. \
                    Nota ausente, invisível ou subnota responde 404 sem corpo.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Nota encontrada",
                    content = @Content(schema = @Schema(implementation = NoteResponse.class))),
            @ApiResponse(responseCode = "400", description = "Id na URL não é um UUID válido"),
            @ApiResponse(responseCode = "404", description = "Nota ausente, invisível ou subnota")
    })
    @GetMapping("/{id}")
    ResponseEntity<NoteResponse> getNote(
            @Parameter(description = "Identificador da nota", example = "019c3000-a111-7000-8000-111111111111")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Listar notas",
            description = """
                    Lista o conjunto visível de notas raiz ao perfil da sessão. \
                    A subnota fica de fora. \
                    profileId, type, lastSeenId, limit e reverse permanecem. \
                    O filtro type restringe esse conjunto. As contagens usam o mesmo corte. \
                    Página vazia responde 404 sem corpo. \
                    Quem inclui MASTER recebe hide em cada item.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Página (`content`, `precedingElements`, `followingElements`, `reverse`)",
                    content = @Content(schema = @Schema(implementation = NotePageResponse.class))),
            @ApiResponse(responseCode = "400", description = "Parâmetros de consulta inválidos"),
            @ApiResponse(responseCode = "404", description = "Nenhum resultado para os critérios informados")
    })
    @GetMapping
    ResponseEntity<NotePageResponse> getNotes(
            @Parameter(description = "Identificador do perfil; filtro opcional — omitido lista o conjunto visível de todos os perfis")
            @RequestParam(required = false) UUID profileId,
            @Parameter(description = "Filtro opcional de tipo; a resposta continua sendo página")
            @RequestParam(required = false) String type,
            @Parameter(description = "Cursor: último id visto na listagem")
            @RequestParam(required = false) UUID lastSeenId,
            @Parameter(description = "Tamanho máximo da página (1–100)", example = "100")
            @RequestParam(defaultValue = "100", required = false) int limit,
            @Parameter(description = "Ordenação descendente quando true", example = "false")
            @RequestParam(defaultValue = "false", required = false) boolean reverse,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

}
