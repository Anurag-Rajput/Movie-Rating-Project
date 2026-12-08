package com.javabrains.catalog.controller;

import com.javabrains.catalog.model.OtpIssuedResponse;
import com.javabrains.catalog.model.OtpRequest;
import com.javabrains.catalog.model.OtpVerificationRequest;
import com.javabrains.catalog.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OtpController {
    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    @PostMapping("/otp/request")
    public ResponseEntity<OtpIssuedResponse> requestOtp(
            @RequestBody OtpRequest request, HttpServletRequest servletRequest) {
        OtpIssuedResponse response = otpService.requestOtp(request, servletRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<Void> verifyOtp(@RequestBody OtpVerificationRequest request) {
        otpService.verifyOtp(request);
        return ResponseEntity.noContent().build();
    }
}
