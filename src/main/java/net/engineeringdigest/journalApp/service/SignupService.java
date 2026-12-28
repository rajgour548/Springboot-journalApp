
package net.engineeringdigest.journalApp.service;

import net.engineeringdigest.journalApp.dto.PendingSignup;
import net.engineeringdigest.journalApp.dto.VerifyRequest;
import java.util.Locale;
import net.engineeringdigest.journalApp.dto.UserDto;
import net.engineeringdigest.journalApp.exception.InvalidRequestException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class SignupService {

    private final UserService userService;
    private final VerificationService verificationService;
    private final PasswordEncoder passwordEncoder;


    public SignupService(
            UserService userService,
            VerificationService verificationService,
            PasswordEncoder passwordEncoder) {

        this.userService = userService;
        this.verificationService = verificationService;
        this.passwordEncoder = passwordEncoder;
    }


    public String initiateSignup(UserDto user) {

        String email = user.getEmail().trim().toLowerCase(Locale.ROOT);
        String username = user.getUserName().trim();

        // Check existing accounts.
        if (userService.findByUserName(username) != null) {
            throw new InvalidRequestException("Username is already registered");
        }

        if (userService.findByEmail(email) != null) {
            throw new InvalidRequestException("Email is already registered");
        }

        // Prepare temporary signup data.
        PendingSignup pendingSignup = new PendingSignup(
                username,
                user.getActualName(),
                email,
                passwordEncoder.encode(user.getPassword()),
                user.isSentimentAnalysis()
        );

        // Store pending signup in Redis.
        verificationService.savePendingSignup(pendingSignup);

        try {
            verificationService.generateAndSendSignupCode(email);

            return "Verification code sent to your email";

        } catch (Exception e) {

            verificationService.deleteSignupVerificationData(email);

            throw e;
        }
    }
    public String verifySignup(VerifyRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        PendingSignup pendingSignup =
                verificationService.getPendingSignup(email);

        if (pendingSignup == null) {
            throw new InvalidRequestException(
                    "Signup session expired. Please register again.");
        }

        boolean valid = verificationService.verifySignupCode(
                email, request.getCode());

        if (!valid) {
            throw new InvalidRequestException(
                    "Invalid or expired verification code");
        }

        try {
            userService.createVerifiedUser(pendingSignup);

            verificationService.deleteSignupVerificationData(email);

            return "Email verified. Account created successfully.";

        } catch (Exception e) {

            verificationService.deleteSignupVerificationData(email);

            throw e;
        }
    }
    public String resendSignupCode(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new InvalidRequestException("Email is required");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        PendingSignup pendingSignup =
                verificationService.getPendingSignup(email);

        if (pendingSignup == null) {
            throw new InvalidRequestException(
                    "Signup session expired. Please register again.");
        }

        // Refresh the pending signup's five-minute TTL.
        verificationService.savePendingSignup(pendingSignup);

        verificationService.generateAndSendSignupCode(email);

        return "Verification code sent again";
    }

}
