package com.sourav.url_shortener.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/**
 * Generates random, case-sensitive Base62 short codes.
 */
@Component
public class ShortCodeGenerator {

	static final int CODE_LENGTH = 7;

	static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

	private final SecureRandom random = new SecureRandom();

	public String generate() {
		char[] code = new char[CODE_LENGTH];
		for (int i = 0; i < CODE_LENGTH; i++) {
			code[i] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
		}
		return new String(code);
	}

}
