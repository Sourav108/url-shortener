package com.sourav.url_shortener.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.sourav.url_shortener.TestcontainersConfiguration;
import com.sourav.url_shortener.entity.ShortUrl;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ShortUrlRepositoryTest {

	@Autowired
	private ShortUrlRepository repository;

	@Test
	void savesAndFindsByShortCode() {
		ShortUrl saved = repository.saveAndFlush(new ShortUrl("abc1234", "https://example.com/page"));

		assertThat(repository.findByShortCode("abc1234")).hasValueSatisfying(found -> {
			assertThat(found.getId()).isEqualTo(saved.getId());
			assertThat(found.getOriginalUrl()).isEqualTo("https://example.com/page");
			assertThat(found.getCreatedAt()).isNotNull();
		});
	}

	@Test
	void unknownShortCodeReturnsEmpty() {
		assertThat(repository.findByShortCode("zzzzzzz")).isEmpty();
	}

	@Test
	void duplicateShortCodeViolatesUniqueConstraint() {
		repository.saveAndFlush(new ShortUrl("dup1234", "https://example.com/a"));

		assertThatThrownBy(() -> repository.saveAndFlush(new ShortUrl("dup1234", "https://example.com/b")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shortCodesDifferingOnlyByCaseAreDistinctRows() {
		ShortUrl lower = repository.saveAndFlush(new ShortUrl("abcdefg", "https://example.com/lower"));
		ShortUrl upper = repository.saveAndFlush(new ShortUrl("ABCDEFG", "https://example.com/upper"));

		assertThat(lower.getId()).isNotEqualTo(upper.getId());
		assertThat(repository.findByShortCode("abcdefg"))
				.map(ShortUrl::getOriginalUrl).hasValue("https://example.com/lower");
		assertThat(repository.findByShortCode("ABCDEFG"))
				.map(ShortUrl::getOriginalUrl).hasValue("https://example.com/upper");
		assertThat(repository.findByShortCode("AbCdEfG")).isEmpty();
	}

	@Test
	void mixedCaseCodesAreStoredAsDistinctCodes() {
		repository.saveAndFlush(new ShortUrl("aB3dE9x", "https://example.com/mixed"));
		repository.saveAndFlush(new ShortUrl("AB3DE9X", "https://example.com/upper"));

		assertThat(repository.count()).isEqualTo(2);
		assertThat(repository.findByShortCode("aB3dE9x"))
				.map(ShortUrl::getOriginalUrl).hasValue("https://example.com/mixed");
		assertThat(repository.findByShortCode("AB3DE9X"))
				.map(ShortUrl::getOriginalUrl).hasValue("https://example.com/upper");
	}

}
