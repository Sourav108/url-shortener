package com.sourav.url_shortener.dto.validation;

import java.net.URI;
import java.net.URISyntaxException;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class HttpUrlValidator implements ConstraintValidator<HttpUrl, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		if (value.isEmpty() || value.chars().anyMatch(Character::isWhitespace)) {
			return false;
		}
		URI uri;
		try {
			uri = new URI(value);
		}
		catch (URISyntaxException ex) {
			return false;
		}
		String scheme = uri.getScheme();
		if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
			return false;
		}
		// Reject userinfo (anything before '@' in the authority): it can disguise the real
		// host (https://google.com@evil.com/) and would store credentials in plain text.
		String authority = uri.getRawAuthority();
		if (authority == null || authority.indexOf('@') >= 0) {
			return false;
		}
		String host = uri.getHost();
		return host != null && !host.isEmpty();
	}

}
