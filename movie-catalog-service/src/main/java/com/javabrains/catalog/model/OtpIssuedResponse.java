package com.javabrains.catalog.model;

public record OtpIssuedResponse(String message, long expiresInSeconds) {
}
