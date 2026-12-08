package com.sourav.url_shortener.dto;

/**
 * One entry of the {@code errors} list in a validation-failure problem response.
 */
public record FieldViolation(String field, String message) {
}
