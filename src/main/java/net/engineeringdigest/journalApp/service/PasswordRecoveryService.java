package net.engineeringdigest.journalApp.service;

import net.engineeringdigest.journalApp.exception.InvalidRequestException;
import net.engineeringdigest.journalApp.entities.User;
import java.util.Locale;
import net.engineeringdigest.journalApp.utils.JwtUtils;
import net.engineeringdigest.journalApp.dto.VerifyRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import net.engineeringdigest.journalApp.dto.ResetPasswordRequest;
import org.springframework.stereotype.Service;

@Service
public class PasswordRecoveryService {
    private final UserService userService;
    private final VerificationService verificationService;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;
    public PasswordRecoveryService(UserService userService,
                                   VerificationService verificationService,
                                   JwtUtils jwtUtils,
                                   PasswordEncoder passwordEncoder) {
        this.userService=userService;
        this.verificationService=verificationService;
        this.jwtUtils=jwtUtils;
        this.passwordEncoder=passwordEncoder;
    }

    public String sendVerificationCode(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new InvalidRequestException("Email is required");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        User user = userService.findByEmail(email);

        if (user == null) {
            throw new InvalidRequestException("Email not registered");
        }

        verificationService.generateAndSendCode(email);

        return "Code sent";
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

        String resetToken =
                jwtUtils.generatePasswordResetToken(user.getUserName());

        return resetToken;
    }
    public String resetPassword(ResetPasswordRequest request) {

        String username =
                jwtUtils.validatePasswordResetToken(request.getResetToken());

        if (username == null) {
            throw new InvalidRequestException(
                    "Invalid or expired password reset token");
        }

        if (request.getNewPassword() == null
                || request.getNewPassword().length() < 8) {
            throw new InvalidRequestException(
                    "Password must contain at least 8 characters");
        }

        User user = userService.findByUserName(username);

        if (user == null) {
            throw new InvalidRequestException(
                    "Invalid password reset request");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.saveUser(user);

        return "Password reset successful";
    }
}
