package com.sourav.url_shortener.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.sourav.url_shortener.TestcontainersConfiguration;
import com.sourav.url_shortener.entity.ShortUrl;
import com.sourav.url_shortener.repository.ShortUrlRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RedirectControllerIT {

	private static final String URL = "https://example.com/some/path?q=1&r=two#section-3";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ShortUrlRepository repository;

	@BeforeEach
	void cleanDatabase() {
		repository.deleteAll();
	}

	@Test
	void knownCodeRedirectsWith302ToExactUrl() throws Exception {
		repository.saveAndFlush(new ShortUrl("abc1234", URL));

		mockMvc.perform(get("/abc1234"))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", URL))
				.andExpect(content().string(""));
	}

	@Test
	void unknownCodeReturns404Problem() throws Exception {
		mockMvc.perform(get("/zzz9999"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Short URL not found"))
				.andExpect(header().doesNotExist("Location"));
	}

	@Test
	void caseVariantOfStoredCodeReturns404() throws Exception {
		repository.saveAndFlush(new ShortUrl("abcdefg", URL));

		mockMvc.perform(get("/ABCDEFG"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Short URL not found"))
				.andExpect(header().doesNotExist("Location"));
	}

	@Test
	void shortenThenRedirectRoundTrip() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/v1/urls").contentType(MediaType.APPLICATION_JSON)
				.content("{\"url\":\"" + URL + "\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		String code = JsonPath.read(created.getResponse().getContentAsString(), "$.shortCode");

		mockMvc.perform(get("/" + code))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", URL));
	}

	@Test
	void getOnShortenEndpointStillReturns405() throws Exception {
		mockMvc.perform(get("/api/v1/urls"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().doesNotExist("Location"));
	}

	@Test
	void postOnShortenEndpointStillReturns201() throws Exception {
		mockMvc.perform(post("/api/v1/urls").contentType(MediaType.APPLICATION_JSON)
				.content("{\"url\":\"https://example.com/x\"}"))
				.andExpect(status().isCreated());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/abc", "/abcdefgh", "/abc-123", "/favicon.ico", "/" })
	void malformedCodesAndRootReturn404(String path) throws Exception {
		mockMvc.perform(get(path))
				.andExpect(status().isNotFound())
				.andExpect(header().doesNotExist("Location"));
	}

	@Test
	void postOnCodePathReturns405() throws Exception {
		repository.saveAndFlush(new ShortUrl("abc1234", URL));

		mockMvc.perform(post("/abc1234"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().doesNotExist("Location"));
		assertThat(repository.count()).isEqualTo(1);
	}

}
