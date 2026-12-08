package com.sourav.url_shortener.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.sourav.url_shortener.dto.ShortenUrlRequest;

import jakarta.validation.Valid;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import({ GlobalExceptionHandlerTest.TestController.class, GlobalExceptionHandler.class })
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

	private static final String SECRET = "db-password=hunter2";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void validationFailureReturns400WithFieldErrors() throws Exception {
		mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"ftp://x.com\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Validation failed"))
				.andExpect(jsonPath("$.errors.length()").value(1))
				.andExpect(jsonPath("$.errors[0].field").value("url"))
				.andExpect(jsonPath("$.errors[0].message").value("must be a valid http or https URL"));
	}

	@Test
	void malformedJsonReturns400WithoutParserDetails() throws Exception {
		mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"url\": "))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Malformed request"))
				.andExpect(jsonPath("$.detail").value("Request body is missing or is not valid JSON."))
				.andExpect(content().string(not(containsString("Unexpected end-of-input"))))
				.andExpect(content().string(not(containsString("jackson"))));
	}

	@Test
	void emptyBodyReturns400() throws Exception {
		mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Malformed request"));
	}

	@Test
	void shortCodeGenerationFailureReturns503() throws Exception {
		mockMvc.perform(get("/test/exhausted"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.detail").value("Could not create a short URL right now. Please try again."))
				.andExpect(content().string(not(containsString(SECRET))));
	}

	@Test
	void shortUrlNotFoundReturns404WithoutExceptionMessage() throws Exception {
		mockMvc.perform(get("/test/missing"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Short URL not found"))
				.andExpect(jsonPath("$.detail").value("No short URL exists for this code."))
				.andExpect(content().string(not(containsString(SECRET))));
	}

	@Test
	void shortUrlNotFoundIsNotLoggedAsError(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/test/missing")).andExpect(status().isNotFound());

		assertThat(output).doesNotContain("ERROR").doesNotContain("Unhandled exception");
	}

	@Test
	void unexpectedExceptionReturnsGeneric500AndLogsStackTrace(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
				.andExpect(content().string(not(containsString(SECRET))));

		assertThat(output).contains("Unhandled exception")
				.contains("java.lang.IllegalStateException: " + SECRET)
				.contains("at com.sourav.url_shortener.exception.GlobalExceptionHandlerTest$TestController.boom");
	}

	@Test
	void unsupportedMediaTypeStillReturns415() throws Exception {
		mockMvc.perform(post("/test/validate").contentType(MediaType.TEXT_PLAIN).content("https://example.com"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415));
	}

	@Test
	void wrongMethodStillReturns405() throws Exception {
		mockMvc.perform(get("/test/validate"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405));
	}

	@Test
	void unknownPathStillReturns404() throws Exception {
		mockMvc.perform(get("/test/does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	@RestController
	static class TestController {

		@PostMapping(path = "/test/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
		String validate(@Valid @RequestBody ShortenUrlRequest request) {
			return "ok";
		}

		@GetMapping("/test/exhausted")
		String exhausted() {
			throw new ShortCodeGenerationException(SECRET);
		}

		@GetMapping("/test/missing")
		String missing() {
			throw new ShortUrlNotFoundException(SECRET);
		}

		@GetMapping("/test/boom")
		String boom() {
			throw new IllegalStateException(SECRET);
		}

	}

}
