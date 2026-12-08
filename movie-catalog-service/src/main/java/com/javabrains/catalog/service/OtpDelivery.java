package com.javabrains.catalog.service;

public interface OtpDelivery {
    void deliver(String subjectId, String purpose, String code);
}
