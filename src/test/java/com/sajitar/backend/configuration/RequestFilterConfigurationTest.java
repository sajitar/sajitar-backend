package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import jakarta.servlet.http.HttpServletRequest;

@DisplayName("RequestFilterConfiguration")
class RequestFilterConfigurationTest {

    @Test
    @DisplayName("Porta de gerenciamento positiva e igual entra na negação")
    void managementPortMatches() {
        final var request = new MockHttpServletRequest("GET", "/notes");
        request.setLocalPort(9090);

        assertThat(RequestFilterConfiguration.denied(request, "/actuator", 9090)).isTrue();
        assertThat(RequestFilterConfiguration.onManagementPort(9090, 80)).isFalse();
        assertThat(RequestFilterConfiguration.onManagementPort(0, 80)).isFalse();
        assertThat(RequestFilterConfiguration.onManagementPort(null, 80)).isFalse();
    }

    @Test
    @DisplayName("Caminho de negócio fora da documentação e do gerenciamento passa")
    void businessPathIsNotDenied() {
        final var request = new MockHttpServletRequest("GET", "/notes");

        assertThat(RequestFilterConfiguration.denied(request, "/actuator", 1)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/v3/api-docs",
            "/v3/api-docs/swagger-config",
            "/swagger-ui.html",
            "/swagger-ui",
            "/swagger-ui/index.html",
            "/webjars",
            "/webjars/swagger-ui/index.html"
    })
    @DisplayName("Documentação e WebJars entram na negação")
    void documentationIsDenied(final String path) {
        final var request = new MockHttpServletRequest("GET", path);

        assertThat(RequestFilterConfiguration.documentation(path)).isTrue();
        assertThat(RequestFilterConfiguration.denied(request, "/actuator", null)).isTrue();
    }

    @Test
    @DisplayName("Caminho de negócio não é documentação")
    void businessPathIsNotDocumentation() {
        assertThat(RequestFilterConfiguration.documentation("/notes")).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "/actuator,/actuator",
            "/actuator/env,/actuator",
            "/manage/ops,/manage/ops",
            "/manage/ops/health,/manage/ops"
    })
    @DisplayName("Base path efetivo entra na negação")
    void managementPathIsDenied(final String path, final String root) {
        final var request = new MockHttpServletRequest("POST", path);

        assertThat(RequestFilterConfiguration.managementPath(path, root)).isTrue();
        assertThat(RequestFilterConfiguration.denied(request, root, null)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "/")
    @DisplayName("Base path vazio não cobre a API")
    void emptyRootDoesNotMatch(final String root) {
        assertThat(RequestFilterConfiguration.managementPath("/health", root)).isFalse();
    }

    @Test
    @DisplayName("Caminho fora do base path não entra na negação de gerenciamento")
    void pathOutsideRootIsOpen() {
        assertThat(RequestFilterConfiguration.managementPath("/notes", "/actuator")).isFalse();
    }

    @Test
    @DisplayName("URI nula ou vazia não tem caminho")
    void missingUriHasNoPath() {
        final var missing = mock(HttpServletRequest.class);
        when(missing.getRequestURI()).thenReturn(null);
        assertThat(RequestFilterConfiguration.requestPath(missing)).isEmpty();

        final var empty = mock(HttpServletRequest.class);
        when(empty.getRequestURI()).thenReturn("");
        assertThat(RequestFilterConfiguration.requestPath(empty)).isEmpty();
    }

    @Test
    @DisplayName("Context path sai do caminho do pedido")
    void contextPathIsRemoved() {
        final var absent = mock(HttpServletRequest.class);
        when(absent.getRequestURI()).thenReturn("/notes");
        when(absent.getContextPath()).thenReturn(null);
        assertThat(RequestFilterConfiguration.requestPath(absent)).isEqualTo("/notes");

        final var empty = mock(HttpServletRequest.class);
        when(empty.getRequestURI()).thenReturn("/notes");
        when(empty.getContextPath()).thenReturn("");
        assertThat(RequestFilterConfiguration.requestPath(empty)).isEqualTo("/notes");

        final var root = mock(HttpServletRequest.class);
        when(root.getRequestURI()).thenReturn("/app");
        when(root.getContextPath()).thenReturn("/app");
        assertThat(RequestFilterConfiguration.requestPath(root)).isEqualTo("/");

        final var nested = mock(HttpServletRequest.class);
        when(nested.getRequestURI()).thenReturn("/app/notes");
        when(nested.getContextPath()).thenReturn("/app");
        assertThat(RequestFilterConfiguration.requestPath(nested)).isEqualTo("/notes");

        final var other = mock(HttpServletRequest.class);
        when(other.getRequestURI()).thenReturn("/notes");
        when(other.getContextPath()).thenReturn("/app");
        assertThat(RequestFilterConfiguration.requestPath(other)).isEqualTo("/notes");
    }

    @Test
    @DisplayName("Raiz do endpoint junta o base path do servidor e o dos endpoints")
    void endpointRootJoinsBases() {
        assertThat(RequestFilterConfiguration.endpointRoot("", "/actuator")).isEqualTo("/actuator");
        assertThat(RequestFilterConfiguration.endpointRoot("/manage", "")).isEqualTo("/manage");
        assertThat(RequestFilterConfiguration.endpointRoot("/manage", "/ops")).isEqualTo("/manage/ops");
        assertThat(RequestFilterConfiguration.healthPath("", "")).isEqualTo("/health");
        assertThat(RequestFilterConfiguration.healthPath("", "/actuator")).isEqualTo("/actuator/health");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "/", "  ", " / " })
    @DisplayName("Base path em branco ou barra vira vazio")
    void blankBaseIsEmpty(final String path) {
        assertThat(RequestFilterConfiguration.canonical(path)).isEmpty();
    }

    @Test
    @DisplayName("Base path ganha barra inicial e perde a final")
    void canonicalNormalizesSlashes() {
        assertThat(RequestFilterConfiguration.canonical(" ops ")).isEqualTo("/ops");
        assertThat(RequestFilterConfiguration.canonical("/actuator/")).isEqualTo("/actuator");
        assertThat(RequestFilterConfiguration.canonical("/actuator")).isEqualTo("/actuator");
    }

}
