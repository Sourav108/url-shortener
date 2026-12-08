package com.sourav.url_shortener.dto;

import com.sourav.url_shortener.dto.validation.HttpUrl;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ShortenUrlRequest(
		@NotBlank @Size(max = 2048) @HttpUrl String url) {
}
