package com.sourav.url_shortener.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.sourav.url_shortener.entity.ShortUrl;

class ShortenUrlResponseTest {

	@Test
	void fromCopiesShortCodeAndOriginalUrl() {
		ShortenUrlResponse response = ShortenUrlResponse.from(new ShortUrl("aB3xY9z", "https://example.com/page"));

		assertThat(response.shortCode()).isEqualTo("aB3xY9z");
		assertThat(response.url()).isEqualTo("https://example.com/page");
	}

}
