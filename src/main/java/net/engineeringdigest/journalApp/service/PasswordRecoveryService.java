package net.engineeringdigest.journalApp.service;

import net.engineeringdigest.journalApp.exception.InvalidRequestException;
import net.engineeringdigest.journalApp.entities.User;
import java.util.Locale;
import net.engineeringdigest.journalApp.utils.JwtUtils;
import net.engineeringdigest.journalApp.dto.VerifyRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import net.engineeringdigest.journalApp.dto.ResetPasswordRequest;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Claims;
import java.util.UUID;

@Service
public class PasswordRecoveryService {
    private final UserService userService;
    private final VerificationService verificationService;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;
    private final RedisService redisService;
    public PasswordRecoveryService(UserService userService,
                                   VerificationService verificationService,
                                   JwtUtils jwtUtils,
                                   PasswordEncoder passwordEncoder,
                                   RedisService redisService) {
        this.userService=userService;
        this.verificationService=verificationService;
        this.jwtUtils=jwtUtils;
        this.passwordEncoder=passwordEncoder;
        this.redisService=redisService;
    }

    public String sendVerificationCode(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new InvalidRequestException("Email is required");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        User user = userService.findByEmail(email);

        if (user != null) {
            verificationService.generateAndSendCode(email);
        }

        return "If an account exists with this email, a verification code has been sent.";
    }
    public String verifyForgotPasswordCode(VerifyRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        boolean valid = verificationService.verifyCode(
                email, request.getCode());

        if (!valid) {
            throw new InvalidRequestException("Invalid or expired code");
        }

        User user = userService.findByEmail(email);

        if (user == null) {
            throw new InvalidRequestException("Invalid or expired code");
        }

        String jti = UUID.randomUUID().toString();

        String resetToken = jwtUtils.generatePasswordResetToken(
                user.getUserName(), jti);

        boolean stored = redisService.setIfAbsent(
                "password_reset:" + jti, "unused", 600);

        if (!stored) {
            throw new IllegalStateException("Could not generate reset token");
        }

        return resetToken;
    }
    public String resetPassword(ResetPasswordRequest request) {

        Claims claims = jwtUtils.validatePasswordResetToken(
                request.getResetToken());

        if (claims == null) {
            throw new InvalidRequestException(
                    "Invalid or expired password reset token");
        }

        if (request.getNewPassword() == null
                || request.getNewPassword().length() < 8) {
            throw new InvalidRequestException(
                    "Password must contain at least 8 characters");
        }

        String username = claims.getSubject();
        String jti = claims.getId();

        User user = userService.findByUserName(username);

        if (user == null) {
            throw new InvalidRequestException(
                    "Invalid password reset request");
        }

        boolean consumed = redisService.consumePasswordResetToken(jti);

        if (!consumed) {
            throw new InvalidRequestException(
                    "Invalid or already used password reset token");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.saveUser(user);

        return "Password reset successful";
    }
}
