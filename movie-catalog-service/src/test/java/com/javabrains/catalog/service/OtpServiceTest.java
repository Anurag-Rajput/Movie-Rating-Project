package com.javabrains.catalog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.javabrains.catalog.config.OtpProperties;
import com.javabrains.catalog.model.OtpRequest;
import com.javabrains.catalog.model.OtpVerificationRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class OtpServiceTest {
    private final StringRedisTemplate redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
    private final OtpDelivery delivery = org.mockito.Mockito.mock(OtpDelivery.class);
    private OtpProperties properties;
    private OtpService service;

    @BeforeEach
    void setUp() {
        properties = new OtpProperties();
        properties.setHashSecret("0123456789abcdef0123456789abcdef");
        properties.getDelivery().setConsoleEnabled(true);
        service = new OtpService(redis, properties, delivery);
    }

    @Test
    void issuesShortLivedCodeWithoutReturningItOrPuttingSubjectInRedisKeys() {
        when(redis.execute(anyRedisScript(), anyList(), any(Object[].class))).thenReturn(1L);

        var response = service.requestOtp(new OtpRequest("user-42", "login"), "192.0.2.10");

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(delivery).deliver(org.mockito.ArgumentMatchers.eq("user-42"),
                org.mockito.ArgumentMatchers.eq("LOGIN"), code.capture());
        assertTrue(code.getValue().matches("[0-9]{6}"));
        assertFalse(response.toString().contains(code.getValue()));
        assertEquals(300, response.expiresInSeconds());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> keys = ArgumentCaptor.forClass(List.class);
        verify(redis, times(2)).execute(anyRedisScript(), keys.capture(), any(Object[].class));
        assertTrue(keys.getAllValues().stream().flatMap(List::stream)
                .noneMatch(key -> key.contains("user-42") || key.contains("192.0.2.10")));
    }

    @Test
    void consumesAValidCodeAtomicallyThroughRedisScript() {
        when(redis.execute(anyRedisScript(), anyList(), any(Object[].class))).thenReturn(1L);

        service.verifyOtp(new OtpVerificationRequest("user-42", "LOGIN", "123456"));

        verify(redis).execute(anyRedisScript(), anyList(), any(Object[].class));
    }

    @Test
    void rejectsCodesAfterTheAttemptLimit() {
        when(redis.execute(anyRedisScript(), anyList(), any(Object[].class))).thenReturn(-2L);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.verifyOtp(new OtpVerificationRequest("user-42", "LOGIN", "123456")));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
    }

    @Test
    void enforcesThePerSubjectIssueLimit() {
        when(redis.execute(anyRedisScript(), anyList(), any(Object[].class))).thenReturn(1L, 0L);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.requestOtp(new OtpRequest("user-42", "LOGIN"), "192.0.2.10"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
        verify(delivery, never()).deliver(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void enforcesThePerClientIssueLimit() {
        when(redis.execute(anyRedisScript(), anyList(), any(Object[].class))).thenReturn(11L);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.requestOtp(new OtpRequest("user-42", "LOGIN"), "192.0.2.10"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
        verify(redis).execute(anyRedisScript(), anyList(), any(Object[].class));
        verify(delivery, never()).deliver(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void refusesToIssueCodesWhenConsoleDeliveryIsDisabled() {
        properties.getDelivery().setConsoleEnabled(false);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> service.requestOtp(new OtpRequest("user-42", "LOGIN"), "192.0.2.10"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, failure.getStatusCode());
        verify(redis, never()).execute(anyRedisScript(), anyList(), any(Object[].class));
    }

    @SuppressWarnings("unchecked")
    private RedisScript<Long> anyRedisScript() {
        return (RedisScript<Long>) any(RedisScript.class);
    }
}
