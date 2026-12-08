package com.sourav.url_shortener.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.sourav.url_shortener.TestcontainersConfiguration;
import com.sourav.url_shortener.entity.ShortUrl;
import com.sourav.url_shortener.repository.ShortUrlRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UrlControllerIT {

	private static final String ENDPOINT = "/api/v1/urls";

	private static final String CODE_PATTERN = "^[0-9A-Za-z]{7}$";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ShortUrlRepository repository;

	@BeforeEach
	void cleanDatabase() {
		repository.deleteAll();
	}

	@ParameterizedTest
	@ValueSource(strings = { "http://example.com/page", "https://example.com/path?q=1#frag" })
	void shortensHttpAndHttpsUrls(String url) throws Exception {
		MvcResult result = mockMvc.perform(postJson(json(url)))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(header().doesNotExist("Location"))
				.andExpect(jsonPath("$.shortCode").value(matchesPattern(CODE_PATTERN)))
				.andExpect(jsonPath("$.url").value(url))
				.andReturn();

		String code = JsonPath.read(result.getResponse().getContentAsString(), "$.shortCode");
		assertThat(repository.findByShortCode(code)).map(ShortUrl::getOriginalUrl).hasValue(url);
	}

	static Stream<Arguments> invalidUrlBodies() {
		String tooLong = "https://example.com/" + "a".repeat(2049 - "https://example.com/".length());
		return Stream.of(
				Arguments.of("missing field", "{}"),
				Arguments.of("null", "{\"url\":null}"),
				Arguments.of("empty", json("")),
				Arguments.of("blank", json("   ")),
				Arguments.of("ftp scheme", json("ftp://example.com/file")),
				Arguments.of("malformed", json("http://exa mple.com")),
				Arguments.of("no scheme", json("example.com")),
				Arguments.of("2049 chars", json(tooLong)));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("invalidUrlBodies")
	void rejectsInvalidUrlWithFieldErrors(String description, String body) throws Exception {
		mockMvc.perform(postJson(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Validation failed"))
				.andExpect(jsonPath("$.errors[0].field").value("url"))
				.andExpect(jsonPath("$.errors[*].field").value(everyItem(is("url"))))
				.andExpect(jsonPath("$.errors[0].message").isNotEmpty());

		assertThat(repository.count()).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"url\": ", "not json", "[" })
	void rejectsMalformedJson(String body) throws Exception {
		mockMvc.perform(postJson(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Malformed request"));

		assertThat(repository.count()).isZero();
	}

	@Test
	void rejectsEmptyBody() throws Exception {
		mockMvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Malformed request"));
	}

	@Test
	void rejectsNonJsonContentType() throws Exception {
		mockMvc.perform(post(ENDPOINT).contentType(MediaType.TEXT_PLAIN).content("https://example.com"))
				.andExpect(status().isUnsupportedMediaType());

		assertThat(repository.count()).isZero();
	}

	@Test
	void sameUrlTwiceGetsDifferentCodes() throws Exception {
		String url = "https://example.com/same";

		String first = shortCodeOf(mockMvc.perform(postJson(json(url))).andExpect(status().isCreated()).andReturn());
		String second = shortCodeOf(mockMvc.perform(postJson(json(url))).andExpect(status().isCreated()).andReturn());

		assertThat(first).isNotEqualTo(second);
		assertThat(repository.count()).isEqualTo(2);
		assertThat(repository.findByShortCode(first)).map(ShortUrl::getOriginalUrl).hasValue(url);
		assertThat(repository.findByShortCode(second)).map(ShortUrl::getOriginalUrl).hasValue(url);
	}

	private static RequestBuilder postJson(String body) {
		return post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private static String json(String url) {
		return "{\"url\":\"" + url + "\"}";
	}

	private static String shortCodeOf(MvcResult result) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), "$.shortCode");
	}

}
