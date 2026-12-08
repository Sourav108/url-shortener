package com.sourav.url_shortener.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.sourav.url_shortener.service.UrlShortenerService;

/**
 * Redirects a short code to its original URL with a 302.
 */
@RestController
public class RedirectController {

	/** Short-code format accepted on the redirect path. The only place this pattern lives. */
	static final String CODE_REGEX = "[0-9A-Za-z]{7}";

	private final UrlShortenerService urlShortenerService;

	public RedirectController(UrlShortenerService urlShortenerService) {
		this.urlShortenerService = urlShortenerService;
	}

	@GetMapping("/{code:" + CODE_REGEX + "}")
	public ResponseEntity<Void> redirect(@PathVariable String code) {
		String url = urlShortenerService.resolve(code);
		return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
	}

}
