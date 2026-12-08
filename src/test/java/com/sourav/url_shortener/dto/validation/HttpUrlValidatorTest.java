package com.sourav.url_shortener.dto.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HttpUrlValidatorTest {

	private final HttpUrlValidator validator = new HttpUrlValidator();

	@ParameterizedTest
	@ValueSource(strings = {
			"http://example.com",
			"https://example.com",
			"https://example.com/path/to/page",
			"https://example.com:8443/path?q=1&r=two#section",
			"http://localhost:8080",
			"http://192.168.0.1/index.html",
			"HTTPS://Example.com/Path",
			"HtTp://example.com",
			"https://sub.domain.example.co.uk/a%20b" })
	void acceptsHttpAndHttpsUrls(String url) {
		assertThat(validator.isValid(url, null)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"ftp://example.com/file.txt",
			"javascript:alert(1)",
			"mailto:someone@example.com",
			"file:///etc/passwd",
			"example.com",
			"www.example.com/path",
			"//example.com/path",
			"http://",
			"https://",
			"http:///path",
			"http:example.com",
			"https://exa mple.com",
			"https://example.com/some path",
			" https://example.com",
			"https://example.com\t",
			"not a url",
			"just-text",
			"",
			"   " })
	void rejectsNonHttpOrMalformedUrls(String url) {
		assertThat(validator.isValid(url, null)).isFalse();
	}

	@Test
	void rejectsUserinfoThatDisguisesTheRealHost() {
		assertThat(validator.isValid("https://google.com@evil.com/", null)).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"https://user:pass@example.com/",
			"https://user@example.com/",
			"https://@example.com/",
			"http://a%40b@example.com/" })
	void rejectsAnyUserinfoComponent(String url) {
		assertThat(validator.isValid(url, null)).isFalse();
	}

	@Test
	void acceptsAtSignOutsideTheAuthority() {
		assertThat(validator.isValid("https://example.com/users/@alice?ref=a@b", null)).isTrue();
	}

	@Test
	void nullIsValidSoNotBlankOwnsRequiredness() {
		assertThat(validator.isValid(null, null)).isTrue();
	}

}
