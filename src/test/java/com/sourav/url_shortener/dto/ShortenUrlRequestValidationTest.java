package com.sourav.url_shortener.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ShortenUrlRequestValidationTest {

	private static ValidatorFactory factory;

	private static Validator validator;

	@BeforeAll
	static void setUp() {
		factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@AfterAll
	static void tearDown() {
		factory.close();
	}

	@Test
	void validUrlHasNoViolations() {
		assertThat(validator.validate(new ShortenUrlRequest("https://example.com"))).isEmpty();
	}

	@Test
	void nullUrlFailsNotBlankOnly() {
		Set<ConstraintViolation<ShortenUrlRequest>> violations = validator.validate(new ShortenUrlRequest(null));

		assertThat(violations).singleElement().satisfies(v -> {
			assertThat(v.getPropertyPath()).hasToString("url");
			assertThat(v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName())
					.isEqualTo("NotBlank");
		});
	}

	@Test
	void nonHttpUrlFailsHttpUrlConstraint() {
		assertThat(validator.validate(new ShortenUrlRequest("ftp://example.com")))
				.singleElement()
				.satisfies(v -> assertThat(v.getMessage()).isEqualTo("must be a valid http or https URL"));
	}

	@Test
	void urlAtMaxLengthIsValid() {
		String url = urlOfLength(2048);

		assertThat(validator.validate(new ShortenUrlRequest(url))).isEmpty();
	}

	@Test
	void urlOverMaxLengthFailsSize() {
		String url = urlOfLength(2049);

		assertThat(validator.validate(new ShortenUrlRequest(url))).singleElement()
				.satisfies(v -> assertThat(v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName())
						.isEqualTo("Size"));
	}

	private static String urlOfLength(int length) {
		String prefix = "https://example.com/";
		return prefix + "a".repeat(length - prefix.length());
	}

}
