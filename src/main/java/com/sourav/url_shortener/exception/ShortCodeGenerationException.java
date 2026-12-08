package com.sourav.url_shortener.exception;

/**
 * Thrown when a unique short code could not be generated within the allowed attempts.
 */
public class ShortCodeGenerationException extends RuntimeException {

	public ShortCodeGenerationException(String message) {
		super(message);
	}

	public ShortCodeGenerationException(String message, Throwable cause) {
		super(message, cause);
	}

}
