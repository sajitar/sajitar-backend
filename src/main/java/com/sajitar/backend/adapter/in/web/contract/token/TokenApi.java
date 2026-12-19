package com.sajitar.backend.adapter.in.web.contract.token;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Tag(name = "Tokens", description = "Abertura de sessão e rotação de tokens JWT.")
@RequestMapping(value = Routes.TOKEN, produces = { APPLICATION_JSON_VALUE })
public interface TokenApi {

    @Operation(
            summary = "Abrir sessão",
            description = """
                    Valida e-mail e senha, cria uma sessão de login e devolve `access.bearer`. \
                    O refresh só é emitido quando o corpo traz `refresh: true`, em `refresh.bearer`. \
                    Se o perfil já estiver no teto de sessões ativas, a mais antiga é encerrada. \
                    Perfil com checker VERIFY_EMAIL exige `code` no corpo: ausente responde 403, mal formado 400, \
                    divergente 401 (o código vigente não muda); \
                    código conferindo exclui o checker e abre a sessão. Sem VERIFY_EMAIL, twoFactor marcado \
                    exige o código de SESSIONS com o mesmo vocabulário (ausente 403, mal formado 400, divergente, checker \
                    ausente ou vencido 401). Limite de tentativas por endereço e e-mail responde 429. \
                    Endpoint público: o header Authorization é ignorado.""")
    @ApiResponse(
            responseCode = "200",
            description = "Sessão aberta: só access.bearer, ou o par access.bearer e refresh.bearer",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @SessionsErrorResponses
    @PostMapping("/sessions")
    ResponseEntity<TokenResponse> postSessions(
            @Valid @RequestBody SessionsRequest request,
            @Parameter(hidden = true) HttpServletRequest http);

    @Operation(
            summary = "Reenviar código de verificação",
            description = """
                    Confere e-mail e senha e, se o perfil ainda tiver checker VERIFY_EMAIL, gera um código novo \
                    (o anterior deixa de valer) e envia o HTML ao e-mail. Já verificado responde 204 sem enviar. \
                    O código não volta no JSON. Limite de tentativas por endereço e e-mail (o mesmo do sessions) \
                    responde 429. Endpoint público: o header Authorization é ignorado.""")
    @ApiResponse(responseCode = "204", description = "Código reenviado ou perfil já verificado")
    @SessionsEmailVerificationErrorResponses
    @PostMapping("/sessions/email/verification")
    ResponseEntity<Void> postSessionsEmailVerification(
            @Valid @RequestBody SessionsEmailVerificationRequest request,
            @Parameter(hidden = true) HttpServletRequest http);

    @Operation(
            summary = "Pedir código de autenticação de dois fatores",
            description = """
                    Confere e-mail e senha e, se o segundo fator for obrigatório (twoFactor marcado) \
                    e o perfil já não tiver VERIFY_EMAIL, cria ou gira o checker SESSIONS e envia o HTML ao e-mail. \
                    Checker com mais de 30 minutos, VERIFY_EMAIL ainda presente ou segundo fator não obrigatório \
                    responde 204 sem enviar. \
                    O código não volta no JSON. Limite de tentativas por endereço e e-mail (o mesmo do sessions) \
                    responde 429. Endpoint público: o header Authorization é ignorado.""")
    @ApiResponse(responseCode = "204", description = "Código enviado ou pedido ignorado")
    @SessionsTwoFactorErrorResponses
    @PostMapping("/sessions/two-factor")
    ResponseEntity<Void> postSessionsTwoFactor(
            @Valid @RequestBody SessionsTwoFactorRequest request,
            @Parameter(hidden = true) HttpServletRequest http);

    @Operation(
            summary = "Rotacionar tokens",
            description = """
                    Troca o refresh vigente por um par novo na mesma sessão e devolve `access.bearer` e `refresh.bearer`: \
                    o refresh apresentado e o access ligado a ele deixam de valer. \
                    Um retry dentro da janela de graça devolve o mesmo par sucessor; fora dela, o reuso \
                    encerra a sessão e responde 401. Perfil com checker VERIFY_EMAIL interno responde 403. \
                    Limite de tentativas por endereço responde 429. \
                    Access JWT não é aceito aqui, nem no header Authorization, que é ignorado.""")
    @ApiResponse(
            responseCode = "200",
            description = "Par novo emitido: access.bearer e refresh.bearer",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @SessionsRefreshErrorResponses
    @PostMapping("/sessions/refresh")
    ResponseEntity<TokenResponse> postSessionsRefresh(
            @Valid @RequestBody SessionsRefreshRequest request,
            @Parameter(hidden = true) HttpServletRequest http);

    @Operation(
            summary = "Listar sessões",
            description = """
                    Lista as sessões de login ativas do perfil autenticado, da mais antiga para a mais recente. \
                    O instante do login está nos 48 bits de tempo do id de cada sessão, e `current` marca a sessão \
                    do Bearer desta requisição. `client` é o User-Agent parseado (omitido se o parse falhar). \
                    Não devolve o JWT nem os jti; lista sem item não é 404.""")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sessões ativas do perfil",
                    content = @Content(schema = @Schema(implementation = SessionsResponse.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ValidationErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Store de sessões indisponível")
    })
    @SecurityRequirement(name = "bearer-jwt")
    @GetMapping("/sessions")
    ResponseEntity<SessionsResponse> getSessions(
            @Parameter(hidden = true) @AuthenticationPrincipal Session session);

    @Operation(
            summary = "Encerrar sessões",
            description = """
                    Encerra em lote as sessões do próprio perfil, removendo o access e o refresh de cada uma. \
                    O Bearer basta quando `ids` traz apenas a sessão corrente; qualquer outra sessão exige `password`. \
                    Tentativas com senha entram no mesmo limite do sessions (429). \
                    O lote é tudo ou nada: 204 se todos os ids forem sessões ativas suas, 404 sem encerrar nada caso contrário.""")
    @ApiResponse(responseCode = "204", description = "Sessões encerradas")
    @SecurityRequirement(name = "bearer-jwt")
    @SessionsSignOutErrorResponses
    @PostMapping("/sessions/signout")
    ResponseEntity<Void> postSessionsSignOut(
            @Parameter(hidden = true) @AuthenticationPrincipal Session session,
            @RequestBody SessionsSignOutRequest request,
            @Parameter(hidden = true) HttpServletRequest http);

}
