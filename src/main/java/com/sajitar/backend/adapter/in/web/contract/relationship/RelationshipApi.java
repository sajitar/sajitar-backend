package com.sajitar.backend.adapter.in.web.contract.relationship;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

@Tag(name = "Relationships", description = "Vínculo direcionado entre dois perfis. A origem é o perfil da sessão no POST. A leitura esconde o bloqueador para a parte bloqueada e omite hide verdadeiro de quem não é MASTER.")
@SecurityRequirement(name = "bearer-jwt")
@RequestMapping(value = Routes.RELATIONSHIP, produces = { APPLICATION_JSON_VALUE })
public interface RelationshipApi {

    @Operation(
            summary = "Criar vínculo",
            description = """
                    A origem é o perfil da sessão. O corpo traz só type. \
                    Omitido, PENDING, ACCEPTED ou outro valor diferente de BLOCKED grava PENDING. \
                    BLOCKED grava BLOCKED. type nulo responde 400 {type}. hide nasce falso.""")
    @ApiResponse(
            responseCode = "200",
            description = "Vínculo criado",
            content = @Content(schema = @Schema(implementation = RelationshipResponse.class)))
    @ApiResponse(responseCode = "404", description = "Alvo ausente, oculto ou com VERIFY_EMAIL para quem não é MASTER")
    @ApiResponse(responseCode = "409", description = "O par já existe")
    @RelationshipWriteErrorResponses
    @PostMapping
    ResponseEntity<RelationshipResponse> postRelationship(
            @Parameter(description = "Perfil alvo. Ausente, nulo ou igual à sessão responde 400.")
            @RequestParam(required = false) UUID targetId,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody(required = false) CreateRelationshipRequest request);

    @Operation(
            summary = "Atualizar o type",
            description = """
                    A origem grava BLOCKED. O alvo grava ACCEPTED. \
                    Os ids vão na query. Quem não vê o par recebe 404 antes do corpo. \
                    Quem vê o par e não é extremo recebe 403 antes do corpo. \
                    BLOCKED com pedido BLOCKED pela origem mantém o par.""")
    @ApiResponse(
            responseCode = "200",
            description = "Vínculo atualizado",
            content = @Content(schema = @Schema(implementation = RelationshipResponse.class)))
    @ApiResponse(responseCode = "404", description = "Par ausente ou oculto")
    @RelationshipWriteErrorResponses
    @PatchMapping
    ResponseEntity<RelationshipResponse> patchRelationship(
            @Parameter(description = "Perfil origem")
            @RequestParam(required = false) UUID originId,
            @Parameter(description = "Perfil alvo")
            @RequestParam(required = false) UUID targetId,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @Valid @RequestBody(required = false) PatchRelationshipRequest request);

    @Operation(
            summary = "Excluir vínculo",
            description = """
                    Em PENDING ou ACCEPTED, a origem e o alvo excluem o par visível. \
                    Em BLOCKED, só a origem exclui. A parte bloqueada recebe 404. \
                    O DELETE não traz corpo.""")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Vínculo excluído"),
            @ApiResponse(responseCode = "404", description = "Par ausente ou oculto")
    })
    @RelationshipWriteErrorResponses
    @DeleteMapping
    ResponseEntity<Void> deleteRelationship(
            @Parameter(description = "Perfil origem")
            @RequestParam(required = false) UUID originId,
            @Parameter(description = "Perfil alvo")
            @RequestParam(required = false) UUID targetId,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Ler o par ou a página",
            description = """
                    originId e targetId vão na query. Os dois juntos devolvem o par, sem página. \
                    Só originId lista pares em que o perfil é a origem, na ordem de target_id, com cursor lastSeenTargetId. \
                    Só targetId lista pares em que o perfil é o alvo, na ordem de origin_id, com cursor lastSeenOriginId. \
                    Sem os dois ids a resposta é 400 {originId} e {targetId}. \
                    type omitido não filtra. No par, type diferente do vigente equivale a vínculo ausente. \
                    Página vazia responde 404. A página JSON contém só content, precedingElements, followingElements e reverse.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Par ou página",
                    content = @Content(schema = @Schema(oneOf = {
                            RelationshipResponse.class, RelationshipPageResponse.class }))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Ids ausentes, UUID inválido, limit inválido ou type desconhecido",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Par ausente, oculto, ou página vazia"),
            @ApiResponse(responseCode = "503", description = "Store de sessões indisponível")
    })
    @GetMapping
    ResponseEntity<?> getRelationships(
            @Parameter(description = "Filtra pares em que o perfil é a origem. Com targetId, pede o par.")
            @RequestParam(required = false) UUID originId,
            @Parameter(description = "Filtra pares em que o perfil é o alvo. Com originId, pede o par.")
            @RequestParam(required = false) UUID targetId,
            @Parameter(description = "Filtro opcional de tipo. No par, valor diferente do vigente equivale a ausente.")
            @RequestParam(required = false) String type,
            @Parameter(description = "Cursor da lista por targetId")
            @RequestParam(required = false) UUID lastSeenOriginId,
            @Parameter(description = "Cursor da lista por originId")
            @RequestParam(required = false) UUID lastSeenTargetId,
            @Parameter(description = "Tamanho máximo da página (1–100)", example = "100")
            @RequestParam(defaultValue = "100", required = false) int limit,
            @Parameter(description = "Ordenação descendente quando true", example = "false")
            @RequestParam(defaultValue = "false", required = false) boolean reverse,
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

}
