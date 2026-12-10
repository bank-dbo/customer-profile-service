package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import ru.arman.config.redis.ContactOtpRedisScripts;
import ru.arman.dto.response.GeneratedOtp;
import ru.arman.entity.OtpVerificationResult;
import ru.arman.metrics.CustomerProfileMetrics;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ContactOtpService {
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration REQUEST_TTL = Duration.ofMinutes(10);
    private static final int MAX_RESENDS = 3;
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${app.security.otp.hmac-secret}")
    private String hmacSecret;

    private final ContactOtpRedisScripts redisScripts;
    private final StringRedisTemplate redisTemplate;
    private final CustomerProfileMetrics metrics;

    public GeneratedOtp generateOtp() {
        String code = String.format(
                Locale.ROOT,
                "%06d",
                SECURE_RANDOM.nextInt(1_000_000)
        );

        return new GeneratedOtp(code, hashCode(code));
    }

    private String hashCode(String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    hmacSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] hash = mac.doFinal(code.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ошибка хеширования OTP", e);
        }
    }

    public void saveOtp(UUID verificationReferenceId, String codeHash) {
        String otpKey = "profile:contact-change:otp:" + verificationReferenceId;
        String cooldownKey = otpKey + ":cooldown";
        String resendCountKey = otpKey + ":resend-count";

        redisTemplate.opsForValue().set(otpKey, codeHash, OTP_TTL);
        redisTemplate.opsForValue().set(cooldownKey, "1", RESEND_COOLDOWN);
        redisTemplate.opsForValue().set(resendCountKey, "0", REQUEST_TTL);
        metrics.otpGenerated();
    }

    public OtpVerificationResult verifyOtp(UUID verificationReferenceId, String code) {
        String otpKey = "profile:contact-change:otp:" + verificationReferenceId;
        String attemptsKey = otpKey + ":attempts";

        String actualHash = hashCode(code);

        Long result = redisTemplate.execute(
                ContactOtpRedisScripts.VERIFY_SCRIPT,
                List.of(otpKey, attemptsKey),
                actualHash,
                String.valueOf(MAX_ATTEMPTS),
                String.valueOf(OTP_TTL.toMillis())
        );

        if (result == null) {
            throw new IllegalStateException("Не удалось проверить OTP");
        }


        return switch (result.intValue()) {
            case 1 -> {
                metrics.otpVerified();
                yield OtpVerificationResult.VERIFIED;
            }
            case 0 -> {
                metrics.otpInvalid();
                yield OtpVerificationResult.INVALID;
            }
            case -1 -> {
                metrics.otpMaxAttempts();
                yield OtpVerificationResult.MAX_ATTEMPTS;
            }
            case -2 -> {
                metrics.otpExpired();
                yield OtpVerificationResult.EXPIRED;
            }
            default -> throw new IllegalStateException(
                    "Неизвестный результат проверки OTP: " + result
            );
        };
    }

    public GeneratedOtp resendOtp(UUID verificationReferenceId, Instant requestExpiresAt) {
        GeneratedOtp generatedOtp = generateOtp();

        String otpKey = "profile:contact-change:otp:" + verificationReferenceId;
        String cooldownKey = otpKey + ":cooldown";
        String resendCountKey = otpKey + ":resend-count";

        long remainingTtl = Duration.between(Instant.now(), requestExpiresAt).toMillis();

        if (remainingTtl <= 0) {
            metrics.otpResendRejected();
            throw new IllegalArgumentException("Срок действия заявки истёк");
        }

        Long result = redisTemplate.execute(
                ContactOtpRedisScripts.RESEND_SCRIPT,
                List.of(otpKey, cooldownKey, resendCountKey),
                generatedOtp.codeHash(),
                String.valueOf(Math.min(OTP_TTL.toMillis(), remainingTtl)),
                String.valueOf(RESEND_COOLDOWN.toMillis()),
                String.valueOf(MAX_RESENDS),
                String.valueOf(remainingTtl)
        );

        if (result == null) {
            throw new IllegalStateException("Не удалось выполнить повторную отправку OTP");
        }

        if (result == -1) {
            metrics.otpResendRejected();
            throw new IllegalArgumentException("Повторно отправить код можно через 60 секунд");
        }

        if (result == -2) {
            metrics.otpResendRejected();
            throw new IllegalArgumentException("Превышено максимальное количество повторных отправок");
        }

        metrics.otpResent();
        return generatedOtp;
    }
}