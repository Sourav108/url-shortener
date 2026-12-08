package com.sourav.url_shortener.exception;

/**
 * Thrown when no short URL exists for a requested short code.
 */
public class ShortUrlNotFoundException extends RuntimeException {

	public ShortUrlNotFoundException(String message) {
		super(message);
	}

}
