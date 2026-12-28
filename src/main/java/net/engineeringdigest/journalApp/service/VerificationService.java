
package net.engineeringdigest.journalApp.service;

import net.engineeringdigest.journalApp.dto.PendingSignup;
import net.engineeringdigest.journalApp.exception.VerificationCooldownException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class VerificationService {
    private static final String FORGOT_USERNAME_COOLDOWN_PREFIX =
            "forgot_username_cooldown_";

    private static final String SIGNUP_CODE_PREFIX = "signup_verify_code_";
    private static final String SIGNUP_ATTEMPTS_PREFIX = "signup_verify_attempts_";
    private static final String SIGNUP_COOLDOWN_PREFIX = "signup_verify_cooldown_";
    private static final String PENDING_SIGNUP_PREFIX = "pending_signup_";

    private static final long CODE_TTL_SECONDS = 300L;
    private static final long RESEND_COOLDOWN_SECONDS = 60L;
    private static final int MAX_ATTEMPTS = 5;

    private static final String CODE_PREFIX = "verify_code_";
    private static final String ATTEMPTS_PREFIX = "verify_attempts_";
    private static final String COOLDOWN_PREFIX = "verify_cooldown_";

    private final RedisService redisService;
    private final BrevoEmailService brevoEmailService;
    private final SecureRandom secureRandom = new SecureRandom();

    public VerificationService(
            RedisService redisService,
            BrevoEmailService brevoEmailService) {
        this.redisService = redisService;
        this.brevoEmailService = brevoEmailService;
    }

    public void generateAndSendCode(String email) {
        String normalizedEmail = normalizeEmail(email);

        String codeKey = CODE_PREFIX + normalizedEmail;
        String attemptsKey = ATTEMPTS_PREFIX + normalizedEmail;
        String cooldownKey = COOLDOWN_PREFIX + normalizedEmail;

        // Only one code-generation request per email per cooldown.
        boolean reserved = redisService.setIfAbsent(
                cooldownKey, "1", RESEND_COOLDOWN_SECONDS);

        if (!reserved) {
            throw new VerificationCooldownException(
                    "Please wait for 60s before requesting another verification code.");
        }

        String code = String.valueOf(
                100000 + secureRandom.nextInt(900000));

        try {
            // Replace any previous code and reset previous attempts.
            redisService.delete(attemptsKey);
            redisService.set(codeKey, code, CODE_TTL_SECONDS);

            brevoEmailService.sendEmail(
                    normalizedEmail,
                    "Your Verification Code",
                    "Your verification code is: " + code);

        } catch (Exception e) {
            // Clean up if storing or sending the code fails.
            redisService.delete(codeKey);
            redisService.delete(attemptsKey);
            redisService.delete(cooldownKey);

            throw new IllegalStateException(
                    "Could not send verification code", e);
        }
    }

    public boolean verifyCode(String email, String code) {
        if (email == null || code == null
                || !code.matches("\\d{6}")) {
            return false;
        }

        String normalizedEmail = normalizeEmail(email);

        long result = redisService.verifyAndConsumeCode(
                CODE_PREFIX + normalizedEmail,
                ATTEMPTS_PREFIX + normalizedEmail,
                code,
                MAX_ATTEMPTS,
                CODE_TTL_SECONDS);

        // Only result 1 means verification succeeded.
        return result == 1;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }


    public void generateAndSendSignupCode(String email) {

        String normalizedEmail = normalizeEmail(email);

        String codeKey = SIGNUP_CODE_PREFIX + normalizedEmail;
        String attemptsKey = SIGNUP_ATTEMPTS_PREFIX + normalizedEmail;
        String cooldownKey = SIGNUP_COOLDOWN_PREFIX + normalizedEmail;

        boolean reserved = redisService.setIfAbsent(
                cooldownKey, "1", RESEND_COOLDOWN_SECONDS);
        if (!reserved) {
            throw new VerificationCooldownException(
                    "Please wait for 60s before requesting another verification code.");
        }
        String code = String.valueOf(
                100000 + secureRandom.nextInt(900000));

        try {
            redisService.delete(attemptsKey);
            redisService.set(codeKey, code, CODE_TTL_SECONDS);

            brevoEmailService.sendEmail(
                    normalizedEmail,
                    "Verify your JournalApp account",
                    "Your JournalApp signup verification code is: " + code
                            + "\nThis code expires in 5 minutes."
            );

        } catch (Exception e) {
            redisService.delete(codeKey);
            redisService.delete(attemptsKey);
            redisService.delete(cooldownKey);

            throw new IllegalStateException(
                    "Could not send signup verification code", e);
        }
    }

    public boolean verifySignupCode(String email, String code) {

        if (email == null || code == null
                || !code.matches("\\d{6}")) {
            return false;
        }

        String normalizedEmail = normalizeEmail(email);

        long result = redisService.verifyAndConsumeCode(
                SIGNUP_CODE_PREFIX + normalizedEmail,
                SIGNUP_ATTEMPTS_PREFIX + normalizedEmail,
                code,
                MAX_ATTEMPTS,
                CODE_TTL_SECONDS
        );

        return result == 1;
    }

    public String getPendingSignupKey(String email) {
        return PENDING_SIGNUP_PREFIX + normalizeEmail(email);
    }

    public void deleteSignupVerificationData(String email) {

        String normalizedEmail = normalizeEmail(email);

        redisService.delete(SIGNUP_CODE_PREFIX + normalizedEmail);
        redisService.delete(SIGNUP_ATTEMPTS_PREFIX + normalizedEmail);
        redisService.delete(SIGNUP_COOLDOWN_PREFIX + normalizedEmail);
        redisService.delete(PENDING_SIGNUP_PREFIX + normalizedEmail);
    }

    public void savePendingSignup(PendingSignup pendingSignup) {

        String key = getPendingSignupKey(pendingSignup.getEmail());

        redisService.set(key, pendingSignup, CODE_TTL_SECONDS);
    }

    public PendingSignup getPendingSignup(String email) {

        String key = getPendingSignupKey(email);

        return redisService.get(key, PendingSignup.class);
    }

    public void checkForgotUsernameCooldown(String email) {
        String normalizedEmail = normalizeEmail(email);

        String cooldownKey =
                FORGOT_USERNAME_COOLDOWN_PREFIX + normalizedEmail;

        boolean reserved = redisService.setIfAbsent(
                cooldownKey, "1", RESEND_COOLDOWN_SECONDS);

        if (!reserved) {
            throw new VerificationCooldownException(
                    "Please wait for 60 seconds before requesting your username again.");
        }
    }

}
