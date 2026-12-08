package com.sourav.url_shortener.service;

import java.util.Locale;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.sourav.url_shortener.dto.ShortenUrlResponse;
import com.sourav.url_shortener.entity.ShortUrl;
import com.sourav.url_shortener.exception.ShortCodeGenerationException;
import com.sourav.url_shortener.exception.ShortUrlNotFoundException;
import com.sourav.url_shortener.repository.ShortUrlRepository;

/**
 * Creates short URLs and resolves short codes back to their original URLs.
 * Deliberately not {@code @Transactional}: each {@code saveAndFlush} runs in
 * its own transaction so a short-code collision can be retried with a fresh
 * code, and {@link #resolve(String)} is a single read.
 * <p>
 * Original URLs are never logged, since they may carry tokens or other secrets.
 */
@Service
public class UrlShortenerService {

	static final int MAX_ATTEMPTS = 5;

	static final String SHORT_CODE_CONSTRAINT = "uk_short_url_short_code";

	private static final Logger log = LoggerFactory.getLogger(UrlShortenerService.class);

	private final ShortUrlRepository repository;

	private final ShortCodeGenerator generator;

	public UrlShortenerService(ShortUrlRepository repository, ShortCodeGenerator generator) {
		this.repository = repository;
		this.generator = generator;
	}

	public ShortenUrlResponse shorten(String url) {
		DataIntegrityViolationException lastCollision = null;
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			String code = generator.generate();
			try {
				ShortUrl saved = repository.saveAndFlush(new ShortUrl(code, url));
				log.info("Created short code {}", saved.getShortCode());
				return ShortenUrlResponse.from(saved);
			}
			catch (DataIntegrityViolationException ex) {
				if (!isShortCodeCollision(ex)) {
					throw ex;
				}
				lastCollision = ex;
				log.warn("Short code collision on {} (attempt {}/{})", code, attempt, MAX_ATTEMPTS);
			}
		}
		throw new ShortCodeGenerationException(
				"Could not generate a unique short code after " + MAX_ATTEMPTS + " attempts", lastCollision);
	}

	/**
	 * Returns the original URL for {@code code}. Matching is case-sensitive.
	 * @throws ShortUrlNotFoundException if no short URL exists for the code
	 */
	public String resolve(String code) {
		return repository.findByShortCode(code)
				.map(ShortUrl::getOriginalUrl)
				.orElseThrow(() -> new ShortUrlNotFoundException("No short URL for code " + code));
	}

	private static boolean isShortCodeCollision(DataIntegrityViolationException ex) {
		for (Throwable t = ex; t != null; t = t.getCause()) {
			if (t instanceof ConstraintViolationException cve && mentionsConstraint(cve.getConstraintName())) {
				return true;
			}
			if (mentionsConstraint(t.getMessage())) {
				return true;
			}
			if (t.getCause() == t) {
				break;
			}
		}
		return false;
	}

	private static boolean mentionsConstraint(String text) {
		return text != null && text.toLowerCase(Locale.ROOT).contains(SHORT_CODE_CONSTRAINT);
	}

}
