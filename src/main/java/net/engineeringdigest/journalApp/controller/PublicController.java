package net.engineeringdigest.journalApp.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jdk.internal.dynalink.support.NameCodec;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import net.engineeringdigest.journalApp.dto.*;
import net.engineeringdigest.journalApp.entities.User;
import net.engineeringdigest.journalApp.exception.InvalidRequestException;
import net.engineeringdigest.journalApp.service.*;
import net.engineeringdigest.journalApp.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;


import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/public")
@Slf4j
@Tag(name="Public Apis",description = "Include signup,login,send-code,verify,forgot-username,reset-password")
public class PublicController {
    @Autowired
    private UserService userService;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private VerificationService verificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SignupService signupService;

    @Autowired
    private PasswordRecoveryService passwordRecoveryService;



    @PostMapping("/signup")
    public ResponseEntity<?> signUP(@Valid @RequestBody UserDto user) {
        String message = signupService.initiateSignup(user);
        return ResponseEntity.ok(message);
    }



    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequestDto loginInfo) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                loginInfo.getUserName(),
                                loginInfo.getPassword()
                        )
                );

        User user = userService.findByUserName(
                loginInfo.getUserName());

        String jwt = jwtUtils.generateToken(authentication);

        Map<String, String> response = new HashMap<>();
        response.put("jwt", jwt);
        response.put("email", user.getEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/send-code")
    public ResponseEntity<?> sendVerificationCode(
            @RequestBody Map<String, String> request) {

        String message = passwordRecoveryService.sendVerificationCode(
                request.get("email"));

        return ResponseEntity.ok(message);
    }


    @PostMapping("/verify")
    public ResponseEntity<?> verifyForgotPasswordCode(
            @RequestBody VerifyRequest request) {

        String resetToken =
                passwordRecoveryService.verifyForgotPasswordCode(request);

        return ResponseEntity.ok(
                java.util.Collections.singletonMap("resetToken", resetToken));
    }

    @PostMapping("/auth/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody ResetPasswordRequest request) {

        String message = passwordRecoveryService.resetPassword(request);

        return ResponseEntity.ok(message);
    }

    @PostMapping("/forgot-username")
    public ResponseEntity<Map<String, String>> forgotUsername(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        if (email == null || email.trim().isEmpty()) {
            throw new InvalidRequestException("Email is required");
        }

        String message = userService.recoverUsername(email.trim());

        Map<String, String> response = new HashMap<>();
        response.put("message", message);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/signup/verify")
    public ResponseEntity<?> verifySignup(
            @RequestBody VerifyRequest request) {

        String message = signupService.verifySignup(request);

        return ResponseEntity.ok(message);
    }

    @PostMapping("/signup/resend-code")
    public ResponseEntity<?> resendSignupCode(
            @RequestBody Map<String, String> request) {

        String message = signupService.resendSignupCode(
                request.get("email"));

        return ResponseEntity.ok(message);
    }

}

