package com.sourav.url_shortener.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sourav.url_shortener.dto.ShortenUrlRequest;
import com.sourav.url_shortener.dto.ShortenUrlResponse;
import com.sourav.url_shortener.service.UrlShortenerService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/urls")
public class UrlController {

	private final UrlShortenerService urlShortenerService;

	public UrlController(UrlShortenerService urlShortenerService) {
		this.urlShortenerService = urlShortenerService;
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ShortenUrlResponse> shorten(@Valid @RequestBody ShortenUrlRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(urlShortenerService.shorten(request.url()));
	}

}
