package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisReactiveAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceInitializationAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.actuate.endpoint.web.WebMvcEndpointHandlerMapping;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.handler.AbstractUrlHandlerMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.pattern.PathPattern;

import com.sajitar.backend.adapter.in.web.BearerAuthenticationEntryPoint;
import com.sajitar.backend.domain.model.token.Session;
import com.sajitar.backend.domain.port.token.AccessTokenDecoder;
import com.sajitar.backend.domain.port.token.SessionStore;

import io.swagger.v3.oas.models.OpenAPI;

@SpringBootTest(classes = ProductionSecurityIntegrationTest.Slice.class)
@ActiveProfiles("PRODUCTION")
@TestPropertySource(locations = "classpath:production-security.properties")
@DisplayName("Segurança HTTP de PRODUCTION")
class ProductionSecurityIntegrationTest {

	private static final String TOKEN_BODY = "{\"token\":[\"must be a valid bearer token\"]}";

	private static final String GOOD = "Bearer good";

	private static final String MASTER = "Bearer master";

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	@DisplayName("GET e HEAD do health são anônimos e sem detalhe")
	void healthIsAnonymousWithoutDetails() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.components").doesNotExist())
				.andExpect(jsonPath("$.details").doesNotExist());
		mockMvc.perform(head("/actuator/health"))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Outro método no health cai na negação")
	void otherHealthMethodIsDenied() throws Exception {
		mockMvc.perform(post("/actuator/health"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
		mockMvc.perform(post("/actuator/health").header("Authorization", GOOD))
				.andExpect(status().isForbidden())
				.andExpect(content().string(""));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"/v3/api-docs",
			"/v3/api-docs/swagger-config",
			"/swagger-ui.html",
			"/swagger-ui",
			"/swagger-ui/index.html",
			"/webjars",
			"/webjars/swagger-ui/index.html",
			"/actuator",
			"/actuator/env"
	})
	@DisplayName("Documentação, WebJars e gerenciamento sem Bearer respondem 401")
	void anonymousDocumentationIsUnauthorized(final String path) throws Exception {
		mockMvc.perform(get(path))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"/v3/api-docs",
			"/swagger-ui.html",
			"/webjars/swagger-ui/index.html",
			"/actuator/env"
	})
	@DisplayName("Bearer aceito na documentação e no gerenciamento responde 403 sem corpo")
	void authenticatedDocumentationIsForbidden(final String path) throws Exception {
		mockMvc.perform(get(path).header("Authorization", GOOD))
				.andExpect(status().isForbidden())
				.andExpect(content().string(""));
		mockMvc.perform(get(path).header("Authorization", MASTER))
				.andExpect(status().isForbidden())
				.andExpect(content().string(""));
	}

	@Test
	@DisplayName("Rotas públicas de negócio não caem na negação")
	void businessRoutesStayReachable() throws Exception {
		mockMvc.perform(post("/profiles"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/tokens/sessions"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/terms/current"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/profiles").header("Authorization", GOOD))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/profiles"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
	}

	@Test
	@DisplayName("Não há mapeamento de documentação, WebJars nem endpoint além do health")
	void documentationAndExtraEndpointsAreUnmapped() {
		assertThat(context.getBeansOfType(OpenAPI.class)).isNotEmpty();
		final var patterns = patterns(context);
		assertThat(patterns)
				.noneMatch(path -> path.contains("swagger")
						|| path.contains("api-docs")
						|| path.contains("/env")
						|| path.contains("/beans")
						|| path.contains("/metrics")
						|| path.contains("/mappings")
						|| path.contains("/loggers")
						|| path.contains("/heapdump")
						|| path.contains("/prometheus"));
		assertThat(patterns).anyMatch(path -> path.endsWith("/health"));
	}

	@SpringBootConfiguration
	@EnableAutoConfiguration(exclude = {
			DataSourceAutoConfiguration.class,
			DataSourceInitializationAutoConfiguration.class,
			DataSourceTransactionManagerAutoConfiguration.class,
			HibernateJpaAutoConfiguration.class,
			DataJpaRepositoriesAutoConfiguration.class,
			DataRedisAutoConfiguration.class,
			DataRedisReactiveAutoConfiguration.class,
			DataRedisRepositoriesAutoConfiguration.class,
			MailSenderAutoConfiguration.class
	})
	@Import({
			RequestFilterConfiguration.class,
			BearerAuthenticationEntryPoint.class,
			LocaleConfiguration.class,
			OpenApiConfiguration.class
	})
	static class Slice {

		static final UUID ACCESS_ID = UUID.fromString("018f5c3a-7b2e-7000-8000-000000000001");

		static final UUID MASTER_ACCESS_ID = UUID.fromString("018f5c3a-7b2e-7000-8000-000000000002");

		@Bean
		AccessTokenDecoder accessTokenDecoder() {
			final var decoder = mock(AccessTokenDecoder.class);
			when(decoder.accessId(anyString())).thenReturn(Optional.empty());
			when(decoder.accessId("good")).thenReturn(Optional.of(ACCESS_ID));
			when(decoder.accessId("master")).thenReturn(Optional.of(MASTER_ACCESS_ID));
			when(decoder.profileId("good")).thenReturn(Optional.of(
					UUID.fromString("018f5c3a-7b2e-7000-8000-000000000004")));
			when(decoder.profileId("master")).thenReturn(Optional.of(
					UUID.fromString("018f5c3a-7b2e-7000-8000-000000000005")));
			return decoder;
		}

		@Bean
		SessionStore sessionStore() {
			final var store = mock(SessionStore.class);
			final var refresh = UUID.fromString("018f5c3a-7b2e-7000-8000-000000000003");
			when(store.findActiveAccess(any())).thenReturn(Optional.empty());
			when(store.findActiveAccess(ACCESS_ID)).thenReturn(Optional.of(
					Session.open(UUID.fromString("018f5c3a-7b2e-7000-8000-000000000004"), ACCESS_ID, refresh)));
			when(store.findActiveAccess(MASTER_ACCESS_ID)).thenReturn(Optional.of(
					Session.open(UUID.fromString("018f5c3a-7b2e-7000-8000-000000000005"), MASTER_ACCESS_ID, refresh)));
			return store;
		}

	}

	private static List<String> patterns(final WebApplicationContext context) {
		final var patterns = new ArrayList<String>();
		context.getBeansOfType(RequestMappingHandlerMapping.class).values()
				.forEach(mapping -> mapping.getHandlerMethods().keySet()
						.forEach(info -> addPatterns(patterns, info)));
		context.getBeansOfType(WebMvcEndpointHandlerMapping.class).values()
				.forEach(mapping -> mapping.getHandlerMethods().keySet()
						.forEach(info -> addPatterns(patterns, info)));
		context.getBeansOfType(AbstractUrlHandlerMapping.class).values().forEach(mapping -> {
			patterns.addAll(mapping.getHandlerMap().keySet());
			mapping.getPathPatternHandlerMap().keySet().stream()
					.map(PathPattern::getPatternString)
					.forEach(patterns::add);
		});
		return patterns;
	}

	private static void addPatterns(final List<String> patterns, final RequestMappingInfo info) {
		final var condition = info.getPathPatternsCondition();
		if (condition != null) {
			condition.getPatterns().forEach(pattern -> patterns.add(pattern.getPatternString()));
		}
	}

}

@SpringBootTest(classes = ProductionSecurityIntegrationTest.Slice.class)
@ActiveProfiles("PRODUCTION")
@TestPropertySource(locations = "classpath:production-security.properties", properties = "management.endpoints.web.base-path=/ops")
@DisplayName("Base path do health em PRODUCTION")
class ProductionManagementSecurityIntegrationTest {

	private static final String TOKEN_BODY = "{\"token\":[\"must be a valid bearer token\"]}";

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	@DisplayName("Health usa o base path efetivo")
	void healthUsesEffectiveBasePath() throws Exception {
		mockMvc.perform(get("/ops/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.components").doesNotExist());
		mockMvc.perform(head("/ops/health"))
				.andExpect(status().isOk());
		mockMvc.perform(post("/ops/health"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
		mockMvc.perform(get("/ops/env").header("Authorization", "Bearer master"))
				.andExpect(status().isForbidden())
				.andExpect(content().string(""));
	}

}

@SpringBootTest(classes = ProductionSecurityIntegrationTest.Slice.class)
@ActiveProfiles("PRODUCTION")
@TestPropertySource(locations = "classpath:production-security.properties", properties = {
		"management.server.port=9090",
		"management.server.base-path=/manage"
})
@DisplayName("Porta de gerenciamento em PRODUCTION")
class ProductionManagementPortSecurityIntegrationTest {

	private static final String TOKEN_BODY = "{\"token\":[\"must be a valid bearer token\"]}";

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	@DisplayName("Pedido na porta de gerenciamento entra na negação")
	void managementPortIsDenied() throws Exception {
		final var health = mockMvc.perform(get("/manage/actuator/health")).andReturn();
		assertThat(health.getResponse().getStatus()).isIn(200, 404);
		mockMvc.perform(post("/manage/actuator/health"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
		mockMvc.perform(get("/other").with(request -> {
			request.setLocalPort(9090);
			return request;
		}))
				.andExpect(status().isUnauthorized())
				.andExpect(content().json(TOKEN_BODY));
		mockMvc.perform(get("/actuator/env").with(request -> {
			request.setLocalPort(9090);
			return request;
		}).header("Authorization", "Bearer master"))
				.andExpect(status().isForbidden())
				.andExpect(content().string(""));
	}

}

@SpringBootTest(classes = ProductionSecurityIntegrationTest.Slice.class, properties = {
		"SPRING_PROFILES_ACTIVE=LOCAL-TEST",
		"springdoc.api-docs.enabled=true",
		"springdoc.swagger-ui.enabled=true"
})
@ActiveProfiles("LOCAL-TEST")
@DisplayName("Documentação fora de PRODUCTION")
class DocumentationSecurityOutsideProductionTest {

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	@DisplayName("Springdoc e Actuator continuam públicos")
	void documentationAndActuatorStayPublic() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk());
		final var docs = mockMvc.perform(get("/v3/api-docs")).andReturn();
		final var swagger = mockMvc.perform(get("/swagger-ui/index.html")).andReturn();
		assertThat(docs.getResponse().getStatus()).isNotIn(401, 403);
		assertThat(swagger.getResponse().getStatus()).isNotIn(401, 403);
	}

}
