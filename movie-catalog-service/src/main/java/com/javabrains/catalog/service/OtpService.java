package com.javabrains.catalog.service;

import com.javabrains.catalog.config.OtpProperties;
import com.javabrains.catalog.model.OtpIssuedResponse;
import com.javabrains.catalog.model.OtpRequest;
import com.javabrains.catalog.model.OtpVerificationRequest;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OtpService {
    private static final Pattern PURPOSE_PATTERN = Pattern.compile("[A-Za-z][A-Za-z0-9_]{1,31}");
    private static final Pattern CODE_PATTERN = Pattern.compile("[0-9]{6}");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final RedisScript<Long> CLIENT_REQUEST_LIMIT_SCRIPT = new DefaultRedisScript<>(
            "local count = redis.call('INCR', KEYS[1]) "
                    + "if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end "
                    + "return count",
            Long.class);

    private static final RedisScript<Long> ISSUE_OTP_SCRIPT = new DefaultRedisScript<>(
            "local count = redis.call('INCR', KEYS[1]) "
                    + "if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end "
                    + "if count > tonumber(ARGV[2]) then return 0 end "
                    + "redis.call('SET', KEYS[2], ARGV[3], 'EX', ARGV[4]) "
                    + "redis.call('SET', KEYS[3], '0', 'EX', ARGV[4]) "
                    + "return 1",
            Long.class);

    private static final RedisScript<Long> VERIFY_OTP_SCRIPT = new DefaultRedisScript<>(
            "local attempts = tonumber(redis.call('GET', KEYS[2]) or '0') "
                    + "if attempts >= tonumber(ARGV[2]) then return -2 end "
                    + "local stored = redis.call('GET', KEYS[1]) "
                    + "if not stored then return -1 end "
                    + "attempts = redis.call('INCR', KEYS[2]) "
                    + "if attempts == 1 then redis.call('EXPIRE', KEYS[2], ARGV[3]) end "
                    + "if stored == ARGV[1] then "
                    + "  redis.call('DEL', KEYS[1], KEYS[2]) "
                    + "  return 1 "
                    + "end "
                    + "if attempts >= tonumber(ARGV[2]) then "
                    + "  redis.call('DEL', KEYS[1]) "
                    + "  return -2 "
                    + "end "
                    + "return 0",
            Long.class);

    private final StringRedisTemplate redis;
    private final OtpProperties properties;
    private final OtpDelivery delivery;

    public OtpService(StringRedisTemplate redis, OtpProperties properties, OtpDelivery delivery) {
        this.redis = redis;
        this.properties = properties;
        this.delivery = delivery;
        validateLimits();
    }

    public OtpIssuedResponse requestOtp(OtpRequest request, String clientAddress) {
        String subjectId = validateSubjectId(request == null ? null : request.subjectId());
        String purpose = validatePurpose(request == null ? null : request.purpose());
        String address = validateClientAddress(clientAddress);
        ensureDeliveryEnabled();
        requireHashSecret();

        String identifier = digest("subject\u0000" + purpose + "\u0000" + subjectId);
        String clientIdentifier = digest("client\u0000" + address);
        String keyPrefix = "otp:{" + identifier + "}";
        String code = generateCode();
        String codeHash = digest("code\u0000" + purpose + "\u0000" + subjectId + "\u0000" + code);

        long clientCount = execute(CLIENT_REQUEST_LIMIT_SCRIPT,
                List.of("otp:client-requests:" + clientIdentifier),
                Long.toString(seconds(properties.getClientRequestWindow())));
        if (clientCount > properties.getMaxRequestsPerClient()) {
            throw tooManyRequests();
        }

        long issued = execute(ISSUE_OTP_SCRIPT,
                List.of(keyPrefix + ":requests", keyPrefix + ":code", keyPrefix + ":attempts"),
                Long.toString(seconds(properties.getSubjectRequestWindow())),
                Integer.toString(properties.getMaxRequestsPerSubject()),
                codeHash,
                Long.toString(seconds(properties.getTimeToLive())));
        if (issued == 0) {
            throw tooManyRequests();
        }

        delivery.deliver(subjectId, purpose, code);
        return new OtpIssuedResponse("OTP issued if the request is eligible.",
                seconds(properties.getTimeToLive()));
    }

    public void verifyOtp(OtpVerificationRequest request) {
        String subjectId = validateSubjectId(request == null ? null : request.subjectId());
        String purpose = validatePurpose(request == null ? null : request.purpose());
        String code = request == null ? null : request.code();
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        }
        requireHashSecret();

        String identifier = digest("subject\u0000" + purpose + "\u0000" + subjectId);
        String keyPrefix = "otp:{" + identifier + "}";
        String codeHash = digest("code\u0000" + purpose + "\u0000" + subjectId + "\u0000" + code);
        long result = execute(VERIFY_OTP_SCRIPT,
                List.of(keyPrefix + ":code", keyPrefix + ":attempts"),
                codeHash,
                Integer.toString(properties.getMaxVerificationAttempts()),
                Long.toString(seconds(properties.getTimeToLive())));

        if (result == -2) {
            throw tooManyRequests();
        }
        if (result != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        }
    }

    private long execute(RedisScript<Long> script, List<String> keys, Object... args) {
        try {
            Long result = redis.execute(script, keys, args);
            if (result == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP store returned no result");
            }
            return result;
        } catch (DataAccessException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "OTP store is unavailable", failure);
        }
    }

    private String digest(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getHashSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", failure);
        }
    }

    private String generateCode() {
        return String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
    }

    private String validateSubjectId(String subjectId) {
        if (subjectId == null || subjectId.isBlank() || subjectId.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A subject ID of 1 to 128 characters is required");
        }
        return subjectId.trim();
    }

    private String validatePurpose(String purpose) {
        if (purpose == null || !PURPOSE_PATTERN.matcher(purpose).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OTP purpose");
        }
        return purpose.toUpperCase(Locale.ROOT);
    }

    private String validateClientAddress(String clientAddress) {
        if (clientAddress == null || clientAddress.isBlank() || clientAddress.length() > 64) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client address is required");
        }
        return clientAddress;
    }

    private void ensureDeliveryEnabled() {
        if (!properties.getDelivery().isConsoleEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No OTP delivery channel is enabled");
        }
    }

    private void requireHashSecret() {
        if (properties.getHashSecret() == null
                || properties.getHashSecret().getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "OTP_HASH_SECRET must contain at least 32 bytes");
        }
    }

    private void validateLimits() {
        requirePositive(properties.getMaxVerificationAttempts(), "otp.max-verification-attempts");
        requirePositive(properties.getMaxRequestsPerSubject(), "otp.max-requests-per-subject");
        requirePositive(properties.getMaxRequestsPerClient(), "otp.max-requests-per-client");
        seconds(properties.getTimeToLive());
        seconds(properties.getSubjectRequestWindow());
        seconds(properties.getClientRequestWindow());
    }

    private void requirePositive(int value, String propertyName) {
        if (value < 1) {
            throw new IllegalArgumentException(propertyName + " must be greater than zero");
        }
    }

    private long seconds(Duration duration) {
        if (duration == null || duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("OTP durations must be greater than zero");
        }
        return Math.max(1, duration.getSeconds());
    }

    private ResponseStatusException tooManyRequests() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "OTP request or verification limit exceeded");
    }
}
