package com.javabrains.catalog.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "otp")
public class OtpProperties {
    private String hashSecret = "";
    private Duration timeToLive = Duration.ofMinutes(5);
    private int maxVerificationAttempts = 5;
    private int maxRequestsPerSubject = 3;
    private Duration subjectRequestWindow = Duration.ofMinutes(10);
    private int maxRequestsPerClient = 10;
    private Duration clientRequestWindow = Duration.ofMinutes(1);
    private Delivery delivery = new Delivery();

    public String getHashSecret() {
        return hashSecret;
    }

    public void setHashSecret(String hashSecret) {
        this.hashSecret = hashSecret;
    }

    public Duration getTimeToLive() {
        return timeToLive;
    }

    public void setTimeToLive(Duration timeToLive) {
        this.timeToLive = timeToLive;
    }

    public int getMaxVerificationAttempts() {
        return maxVerificationAttempts;
    }

    public void setMaxVerificationAttempts(int maxVerificationAttempts) {
        this.maxVerificationAttempts = maxVerificationAttempts;
    }

    public int getMaxRequestsPerSubject() {
        return maxRequestsPerSubject;
    }

    public void setMaxRequestsPerSubject(int maxRequestsPerSubject) {
        this.maxRequestsPerSubject = maxRequestsPerSubject;
    }

    public Duration getSubjectRequestWindow() {
        return subjectRequestWindow;
    }

    public void setSubjectRequestWindow(Duration subjectRequestWindow) {
        this.subjectRequestWindow = subjectRequestWindow;
    }

    public int getMaxRequestsPerClient() {
        return maxRequestsPerClient;
    }

    public void setMaxRequestsPerClient(int maxRequestsPerClient) {
        this.maxRequestsPerClient = maxRequestsPerClient;
    }

    public Duration getClientRequestWindow() {
        return clientRequestWindow;
    }

    public void setClientRequestWindow(Duration clientRequestWindow) {
        this.clientRequestWindow = clientRequestWindow;
    }

    public Delivery getDelivery() {
        return delivery;
    }

    public void setDelivery(Delivery delivery) {
        this.delivery = delivery;
    }

    public static class Delivery {
        private boolean consoleEnabled;

        public boolean isConsoleEnabled() {
            return consoleEnabled;
        }

        public void setConsoleEnabled(boolean consoleEnabled) {
            this.consoleEnabled = consoleEnabled;
        }
    }
}
