package com.sajitar.backend.domain.validation.profile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;

import net.minidev.json.JSONArray;
import net.minidev.json.JSONObject;
import net.minidev.json.parser.JSONParser;

import lombok.experimental.UtilityClass;

/**
 * Carrega exemplos compartilhados de validação de nick a partir de
 * {@code /fixtures/nick-validation.json}.
 */
@UtilityClass
final class NickConstraintFixture {

	private static final String RESOURCE = "/fixtures/nick-validation.json";

	private static final List<NickScenario> VALID;
	private static final List<NickScenario> INVALID_PATTERN;
	private static final List<NickScenario> REJECTED_NULL_OR_BLANK;
	private static final NickConstraintSample NICK_PATTERN_VIOLATION;
	private static final NickConstraintSample NICK_SIZE_VIOLATION;

	static {
		try (var in = NickConstraintFixture.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				throw new IllegalStateException("Missing classpath resource: " + RESOURCE);
			}
			final var parser = new JSONParser(JSONParser.MODE_JSON_SIMPLE);
			final var root = (JSONObject) parser.parse(new InputStreamReader(in, StandardCharsets.UTF_8));

			VALID = toNickScenarios((JSONArray) root.get("valid"));
			INVALID_PATTERN = toNickScenarios((JSONArray) root.get("invalidPattern"));
			REJECTED_NULL_OR_BLANK = toNickScenarios((JSONArray) root.get("rejectedNullOrBlank"));

			NICK_PATTERN_VIOLATION = toConstraintSample((JSONObject) root.get("nickPatternViolation"));
			NICK_SIZE_VIOLATION = toConstraintSample((JSONObject) root.get("nickSizeViolation"));
		} catch (final Exception e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	static Stream<Arguments> validNickArguments() {
		return VALID.stream().map(s -> Arguments.of(s.nick(), s.failureDescription()));
	}

	static Stream<Arguments> invalidPatternArguments() {
		return INVALID_PATTERN.stream().map(s -> Arguments.of(s.nick(), s.failureDescription()));
	}

	static Stream<Arguments> rejectedNullOrBlankArguments() {
		return REJECTED_NULL_OR_BLANK.stream().map(s -> Arguments.of(s.nick(), s.failureDescription()));
	}

	static NickConstraintSample nickPatternViolation() {
		return NICK_PATTERN_VIOLATION;
	}

	static NickConstraintSample nickSizeViolation() {
		return NICK_SIZE_VIOLATION;
	}

	private static NickConstraintSample toConstraintSample(final JSONObject jakarta) {
		final var failures = (JSONObject) jakarta.get("failureDescriptions");
		return new NickConstraintSample(
				Objects.requireNonNull((String) jakarta.get("sampleInvalidValue")),
				Objects.requireNonNull((String) jakarta.get("expectedMessage")),
				Objects.requireNonNull((String) jakarta.get("expectedPropertyPath")),
				Objects.requireNonNull((String) failures.get("violationCount")),
				Objects.requireNonNull((String) failures.get("constraintAnnotation")),
				Objects.requireNonNull((String) failures.get("message")),
				Objects.requireNonNull((String) failures.get("propertyPath")));
	}

	private static List<NickScenario> toNickScenarios(final JSONArray array) {
		return array.stream().map(NickConstraintFixture::toNickScenario).toList();
	}

	private static NickScenario toNickScenario(final Object element) {
		final var obj = (JSONObject) element;
		final Object rawNick = obj.get("nick");
		final String nick = rawNick == null ? null : (String) rawNick;
		final String failureDescription = Objects.requireNonNull((String) obj.get("failureDescription"));
		return new NickScenario(nick, failureDescription);
	}

	record NickScenario(String nick, String failureDescription) {
	}

	record NickConstraintSample(
			String sampleInvalidValue,
			String expectedMessage,
			String expectedPropertyPath,
			String failureDescriptionViolationCount,
			String failureDescriptionConstraintAnnotation,
			String failureDescriptionMessage,
			String failureDescriptionPropertyPath) {
	}
}
