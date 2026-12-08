package com.sourav.url_shortener.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class ShortCodeGeneratorTest {

	private static final int SAMPLE_SIZE = 10_000;

	private final ShortCodeGenerator generator = new ShortCodeGenerator();

	@Test
	void generatesSevenCharacterCode() {
		assertThat(generator.generate()).hasSize(7);
	}

	@Test
	void generatesOnlyBase62Characters() {
		for (int i = 0; i < 1_000; i++) {
			assertThat(generator.generate()).matches("^[0-9A-Za-z]{7}$");
		}
	}

	@Test
	void generatesNearlyAllDistinctCodes() {
		Set<String> codes = new HashSet<>();
		for (int i = 0; i < SAMPLE_SIZE; i++) {
			codes.add(generator.generate());
		}

		// 62^7 is about 3.5e12 codes, so even one collision in 10k is very unlikely.
		// The bound tolerates a few to keep the test non-flaky.
		assertThat(codes).hasSizeGreaterThanOrEqualTo(SAMPLE_SIZE - 10);
	}

	@Test
	void usesTheWholeAlphabet() {
		Set<Character> seen = new HashSet<>();
		for (int i = 0; i < SAMPLE_SIZE; i++) {
			generator.generate().chars().forEach(c -> seen.add((char) c));
		}

		Set<Character> alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
				.chars().mapToObj(c -> (char) c).collect(Collectors.toSet());
		assertThat(seen).isEqualTo(alphabet);
	}

}
