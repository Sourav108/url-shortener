package com.sourav.url_shortener.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.sourav.url_shortener.TestcontainersConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ShortUrlMappingTest {

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void persistAssignsIdAndCreatedAtAndRoundTripsFields() {
		Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);
		String url = "https://example.com/" + "a".repeat(2020);

		ShortUrl saved = entityManager.persistFlushFind(new ShortUrl("aB3xY9z", url));

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getShortCode()).isEqualTo("aB3xY9z");
		assertThat(saved.getOriginalUrl()).isEqualTo(url).hasSize(2040);
		assertThat(saved.getCreatedAt()).isNotNull()
				.isBetween(before.minusSeconds(1), Instant.now().plusSeconds(1));
	}

	@Test
	void newEntityHasNoCreatedAtBeforePersist() {
		assertThat(new ShortUrl("aB3xY9z", "https://example.com").getCreatedAt()).isNull();
	}

}
