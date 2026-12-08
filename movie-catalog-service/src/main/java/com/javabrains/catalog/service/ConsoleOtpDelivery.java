package com.javabrains.catalog.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConsoleOtpDelivery implements OtpDelivery {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConsoleOtpDelivery.class);

    @Override
    public void deliver(String subjectId, String purpose, String code) {
        LOGGER.info("Development OTP issued: subjectId={} purpose={} code={}", subjectId, purpose, code);
    }
}
