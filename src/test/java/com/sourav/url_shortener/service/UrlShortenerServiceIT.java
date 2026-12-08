package com.sourav.url_shortener.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.sourav.url_shortener.TestcontainersConfiguration;
import com.sourav.url_shortener.dto.ShortenUrlResponse;
import com.sourav.url_shortener.entity.ShortUrl;
import com.sourav.url_shortener.exception.ShortCodeGenerationException;
import com.sourav.url_shortener.exception.ShortUrlNotFoundException;
import com.sourav.url_shortener.repository.ShortUrlRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class UrlShortenerServiceIT {

	private static final String URL = "https://example.com/some/long/path?q=secret-token";

	@Autowired
	private UrlShortenerService service;

	@Autowired
	private ShortUrlRepository repository;

	@MockitoBean
	private ShortCodeGenerator generator;

	@BeforeEach
	void cleanDatabase() {
		repository.deleteAll();
	}

	@Test
	void shortenPersistsUrlUnderGeneratedCode(CapturedOutput output) {
		when(generator.generate()).thenReturn("abc1234");

		ShortenUrlResponse response = service.shorten(URL);

		assertThat(response).isEqualTo(new ShortenUrlResponse("abc1234", URL));
		assertThat(repository.findByShortCode("abc1234")).hasValueSatisfying(saved -> {
			assertThat(saved.getOriginalUrl()).isEqualTo(URL);
			assertThat(saved.getCreatedAt()).isNotNull();
		});
		assertThat(output).contains("Created short code abc1234").doesNotContain(URL);
	}

	@Test
	void retriesWithNewCodeOnCollision(CapturedOutput output) {
		repository.saveAndFlush(new ShortUrl("taken01", "https://existing.example.com"));
		when(generator.generate()).thenReturn("taken01", "fresh01");

		ShortenUrlResponse response = service.shorten(URL);

		assertThat(response.shortCode()).isEqualTo("fresh01");
		verify(generator, times(2)).generate();
		assertThat(repository.count()).isEqualTo(2);
		assertThat(repository.findByShortCode("taken01")).map(ShortUrl::getOriginalUrl)
				.hasValue("https://existing.example.com");
		assertThat(repository.findByShortCode("fresh01")).map(ShortUrl::getOriginalUrl).hasValue(URL);
		assertThat(output).contains("Short code collision on taken01 (attempt 1/5)").doesNotContain(URL);
	}

	@Test
	void throwsAfterFiveCollisions() {
		repository.saveAndFlush(new ShortUrl("taken01", "https://existing.example.com"));
		when(generator.generate()).thenReturn("taken01");

		assertThatThrownBy(() -> service.shorten(URL))
				.isInstanceOf(ShortCodeGenerationException.class)
				.hasCauseInstanceOf(DataIntegrityViolationException.class);

		verify(generator, times(UrlShortenerService.MAX_ATTEMPTS)).generate();
		assertThat(repository.count()).isEqualTo(1);
	}

	@Test
	void nonCollisionIntegrityViolationIsNotRetried() {
		when(generator.generate()).thenReturn("long001", "long002");
		String tooLong = "https://example.com/" + "a".repeat(2100);

		assertThatThrownBy(() -> service.shorten(tooLong))
				.isInstanceOf(DataIntegrityViolationException.class)
				.isNotInstanceOf(ShortCodeGenerationException.class);

		verify(generator, times(1)).generate();
		assertThat(repository.count()).isZero();
	}

	@Test
	void resolveReturnsOriginalUrl() {
		repository.saveAndFlush(new ShortUrl("abc1234", URL));

		assertThat(service.resolve("abc1234")).isEqualTo(URL);
	}

	@Test
	void resolveUnknownCodeThrowsNotFound() {
		assertThatThrownBy(() -> service.resolve("nope123"))
				.isInstanceOf(ShortUrlNotFoundException.class)
				.hasMessageContaining("nope123");
	}

	@Test
	void resolveIsCaseSensitive() {
		repository.saveAndFlush(new ShortUrl("abcdefg", URL));

		assertThatThrownBy(() -> service.resolve("ABCDEFG"))
				.isInstanceOf(ShortUrlNotFoundException.class)
				.message().doesNotContain(URL);
		assertThat(service.resolve("abcdefg")).isEqualTo(URL);
	}

	@Test
	void resolveDoesNotLogOriginalUrl(CapturedOutput output) {
		repository.saveAndFlush(new ShortUrl("abc1234", URL));

		service.resolve("abc1234");
		assertThatThrownBy(() -> service.resolve("missing"))
				.isInstanceOf(ShortUrlNotFoundException.class);

		assertThat(output).doesNotContain(URL).doesNotContain("secret-token");
	}

}
