package com.javabrains.catalog.model;

public record OtpVerificationRequest(String subjectId, String purpose, String code) {
}
