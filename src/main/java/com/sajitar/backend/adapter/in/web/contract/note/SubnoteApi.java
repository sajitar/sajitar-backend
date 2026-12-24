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

@Tag(name = "Subnotes", description = "Operações de criação, atualização, exclusão e consulta de subnotas presas a uma nota raiz.")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping(value = Routes.SUBNOTE, produces = { APPLICATION_JSON_VALUE })
public interface SubnoteApi {

    @Operation(
            summary = "Criar subnota",
            description = "Cria uma subnota no perfil da sessão e a prende à nota pai da query noteId. Corpo: type e content. noteId e edited extras são ignorados. READER grava hide verdadeiro. MASTER e WRITER gravam hide falso. Quem inclui MASTER recebe hide na resposta.")
    @ApiResponse(
            responseCode = "200",
            description = "Subnota criada com sucesso",
            content = @Content(schema = @Schema(implementation = SubnoteResponse.class)))
    @ApiResponse(
            responseCode = "400",
            description = "Corpo inválido, noteId ausente ou malformado",
            content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Perfil da sessão ausente, nota pai inexistente, subnota usada como pai ou nota pai invisível")
    @PostMapping
    ResponseEntity<SubnoteResponse> postSubnote(
            @Parameter(description = "Identificador da nota raiz")
            @RequestParam(required = false) UUID noteId,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody CreateSubnoteRequest request);

    @Operation(
            summary = "Atualizar subnota",
            description = """
                    Substitui type e content. A validação do corpo corre antes da leitura. \
                    Subnota ausente, invisível ou nota raiz responde 404 sem corpo. \
                    Subnota de outro autor responde 403 {id}, inclusive o autor da nota pai e MASTER. \
                    O autor da subnota com a nota pai invisível responde 403 {id}. \
                    O PUT preserva noteId e hide. A mudança real marca edited. \
                    Sem mudança real o servidor não grava. \
                    O identificador vem exclusivamente da URL.""")
    @ApiResponse(
            responseCode = "200",
            description = "Subnota atualizada com sucesso",
            content = @Content(schema = @Schema(implementation = SubnoteResponse.class)))
    @ApiResponse(responseCode = "404", description = "Subnota ausente, invisível ou nota raiz")
    @SubnoteWriteErrorResponses
    @PutMapping("/{id}")
    ResponseEntity<SubnoteResponse> putSubnote(
            @Parameter(description = "Identificador da subnota", example = "019c3000-a211-7000-8000-aaaaaaaaaaaa")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody UpdateSubnoteRequest request);

    @Operation(
            summary = "Atualizar subnota parcialmente",
            description = """
                    Atualiza type e/ou content. A validação do corpo corre antes da leitura. \
                    Campo omitido permanece inalterado. content nulo ou em branco retorna 400. \
                    Subnota ausente, invisível ou nota raiz responde 404 sem corpo. \
                    Subnota de outro autor responde 403 {id}, inclusive o autor da nota pai e MASTER. \
                    O autor da subnota com a nota pai invisível responde 403 {id}. \
                    O PATCH preserva noteId e hide. A mudança real marca edited. \
                    Sem mudança real o servidor não grava. \
                    O identificador vem exclusivamente da URL.""")
    @ApiResponse(
            responseCode = "200",
            description = "Subnota atualizada com sucesso",
            content = @Content(schema = @Schema(implementation = SubnoteResponse.class)))
    @ApiResponse(responseCode = "404", description = "Subnota ausente, invisível ou nota raiz")
    @SubnoteWriteErrorResponses
    @PatchMapping("/{id}")
    ResponseEntity<SubnoteResponse> patchSubnote(
            @Parameter(description = "Identificador da subnota", example = "019c3000-a211-7000-8000-aaaaaaaaaaaa")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody PatchSubnoteRequest request);

    @Operation(
            summary = "Excluir subnota",
            description = """
                    Remove a subnota visível. Cabe ao autor da subnota, ao autor da nota pai ou a quem inclui MASTER. \
                    Subnota ausente, invisível ou nota raiz responde 404 sem corpo. \
                    Subnota visível que não cabe a nenhum deles responde 403 {id}.""")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Subnota excluída com sucesso"),
            @ApiResponse(responseCode = "400", description = "Id na URL não é um UUID válido"),
            @ApiResponse(responseCode = "403", description = "A subnota é visível e o perfil da sessão não pode excluí-la",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Subnota ausente, invisível ou nota raiz")
    })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteSubnote(
            @Parameter(description = "Identificador da subnota", example = "019c3000-a211-7000-8000-aaaaaaaaaaaa")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Obter subnota por id",
            description = """
                    Retorna a subnota visível ao perfil da sessão. \
                    O autor da subnota, o autor da nota pai e quem inclui MASTER veem sempre. \
                    O terceiro vê só pela interseção. \
                    Quem inclui MASTER recebe hide. Quem não inclui MASTER omite hide. \
                    Subnota ausente, invisível ou nota raiz responde 404 sem corpo.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Subnota encontrada",
                    content = @Content(schema = @Schema(implementation = SubnoteResponse.class))),
            @ApiResponse(responseCode = "400", description = "Id na URL não é um UUID válido"),
            @ApiResponse(responseCode = "404", description = "Subnota ausente, invisível ou nota raiz")
    })
    @GetMapping("/{id}")
    ResponseEntity<SubnoteResponse> getSubnote(
            @Parameter(description = "Identificador da subnota", example = "019c3000-a211-7000-8000-aaaaaaaaaaaa")
            @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Listar subnotas",
            description = """
                    Lista o conjunto visível de subnotas ao perfil da sessão. \
                    A nota raiz fica de fora. \
                    noteId, profileId, type, lastSeenId, limit e reverse permanecem. \
                    O filtro type restringe esse conjunto. As contagens usam o mesmo corte. \
                    Página vazia responde 404 sem corpo. \
                    Quem inclui MASTER recebe hide em cada item.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Página (`content`, `precedingElements`, `followingElements`, `reverse`)",
                    content = @Content(schema = @Schema(implementation = SubnotePageResponse.class))),
            @ApiResponse(responseCode = "400", description = "Parâmetros de consulta inválidos"),
            @ApiResponse(responseCode = "404", description = "Nenhum resultado para os critérios informados")
    })
    @GetMapping
    ResponseEntity<SubnotePageResponse> getSubnotes(
            @Parameter(description = "Identificador da nota raiz; filtro opcional")
            @RequestParam(required = false) UUID noteId,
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
