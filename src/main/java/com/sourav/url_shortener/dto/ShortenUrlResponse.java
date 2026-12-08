package com.sourav.url_shortener.dto;

import com.sourav.url_shortener.entity.ShortUrl;

public record ShortenUrlResponse(String shortCode, String url) {

	public static ShortenUrlResponse from(ShortUrl shortUrl) {
		return new ShortenUrlResponse(shortUrl.getShortCode(), shortUrl.getOriginalUrl());
	}

}
