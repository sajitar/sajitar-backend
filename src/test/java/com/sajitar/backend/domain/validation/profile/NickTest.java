package com.sajitar.backend.domain.validation.profile;

import static com.sajitar.backend.domain.validation.profile.Nick.Validation.validate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.sajitar.backend.domain.validation.profile.NickConstraintFixture.NickConstraintSample;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

/**
 * Testes da anotação {@link Nick} do perfil, organizados no estilo
 * <em>given</em> / <em>when</em> / <em>then</em>
 * (entrada e dados na fase <em>given</em>, execução de
 * {@link Nick.Validation#validate(String)} na fase <em>when</em>
 * e asserções na fase <em>then</em>).
 */
@DisplayName("Anotação @Nick (perfil)")
public class NickTest {

	@Nested
	@DisplayName("Valores aceitos")
	class AcceptedValues {

		@ParameterizedTest(name = "[{index}] {1}")
		@MethodSource("com.sajitar.backend.domain.validation.profile.NickConstraintFixture#validNickArguments")
		void returnsInputWhenValid(final String nick, final String failureDescription) {
			// Given
			final var input = nick;
			final var description = failureDescription;

			// When
			final var result = whenNickIsValidated(input);

			// Then
			assertThat(result).as(description).isEqualTo(input);
		}

		@Test
		@DisplayName("Mensagem de violação vem do @Pattern quando o formato é inválido")
		void exposesPatternConstraintDetailsWhenInvalid() {
			// Given
			final NickConstraintSample sample = NickConstraintFixture.nickPatternViolation();

			// When
			final var violations = whenNickIsValidatedExpectingViolations(
					sample.sampleInvalidValue(),
					sample.failureDescriptionViolationCount());

			// Then
			thenSingleViolationMatchesConstraint(violations, sample, jakarta.validation.constraints.Pattern.class);
		}

		@Test
		@DisplayName("Mensagem de violação vem do @Size quando excede o máximo permitido")
		void exposesSizeConstraintDetailsWhenTooLong() {
			// Given
			final NickConstraintSample sample = NickConstraintFixture.nickSizeViolation();

			// When
			final var violations = whenNickIsValidatedExpectingViolations(
					sample.sampleInvalidValue(),
					sample.failureDescriptionViolationCount());

			// Then
			thenSingleViolationMatchesConstraint(violations, sample, jakarta.validation.constraints.Size.class);
		}
	}

	@Nested
	@DisplayName("Valores rejeitados (nulos)")
	class RejectedNullOrBlank {

		@ParameterizedTest(name = "[{index}] {1}")
		@MethodSource("com.sajitar.backend.domain.validation.profile.NickConstraintFixture#rejectedNullOrBlankArguments")
		void throwsWhenNull(final String nick, final String failureDescription) {
			// Given
			final var input = nick;
			final var description = failureDescription;

			// When
			final var violations = whenNickIsValidatedExpectingViolations(input, description);

			// Then
			assertThat(violations).as(description).isNotEmpty();
			if (Objects.isNull(input)) {
				assertThat(annotationTypes(violations)).as(description).contains(jakarta.validation.constraints.NotNull.class);
			}
		}
	}

	@Nested
	@DisplayName("Valores rejeitados (padrão / nick mal formado)")
	class RejectedInvalidPattern {

		@ParameterizedTest(name = "[{index}] {1}")
		@MethodSource("com.sajitar.backend.domain.validation.profile.NickConstraintFixture#invalidPatternArguments")
		void throwsWhenPatternInvalid(final String nick, final String failureDescription) {
			// Given
			final var input = nick;
			final var description = failureDescription;

			// When
			final var violations = whenNickIsValidatedExpectingViolations(input, description);

			// Then
			thenViolationsIncludePatternConstraint(violations, description);
		}
	}

	private static String whenNickIsValidated(final String input) {
		return validate(input);
	}

	private static Set<ConstraintViolation<?>> whenNickIsValidatedExpectingViolations(final String input, final String assertionDescription) {
		final var thrown = catchThrowable(() -> validate(input));
		assertThat(thrown).as(assertionDescription).isInstanceOf(ConstraintViolationException.class);
		return ((ConstraintViolationException) thrown).getConstraintViolations();
	}

	private static void thenViolationsIncludePatternConstraint(final Set<ConstraintViolation<?>> violations, final String failureDescription) {
		assertThat(violations).as(failureDescription).isNotEmpty();
		assertThat(annotationTypes(violations)).as(failureDescription)
				.contains(jakarta.validation.constraints.Pattern.class);
	}

	private static void thenSingleViolationMatchesConstraint(
			final Set<ConstraintViolation<?>> violations,
			final NickConstraintSample sample,
			final Class<?> constraintAnnotation) {
		assertThat(violations).as(sample.failureDescriptionViolationCount()).hasSize(1);
		final var violation = violations.iterator().next();
		assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType())
				.as(sample.failureDescriptionConstraintAnnotation())
				.isEqualTo(constraintAnnotation);
		assertThat(violation.getMessage())
				.as(sample.failureDescriptionMessage())
				.isEqualTo(sample.expectedMessage());
		assertThat(violation.getPropertyPath().toString())
				.as(sample.failureDescriptionPropertyPath())
				.isEqualTo(sample.expectedPropertyPath());
	}

	private static Set<Class<?>> annotationTypes(final Set<ConstraintViolation<?>> violations) {
		return violations.stream()
				.map(v -> v.getConstraintDescriptor().getAnnotation().annotationType())
				.collect(Collectors.toSet());
	}
}
