
package net.engineeringdigest.journalApp.config;

import net.engineeringdigest.journalApp.entities.User;
import net.engineeringdigest.journalApp.service.UserDetailsServiceImpl;
import net.engineeringdigest.journalApp.service.UserService;
import net.engineeringdigest.journalApp.utils.JwtUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;

@Component
public class OAuth2LoginSuccessHandler
        implements AuthenticationSuccessHandler {

    private final UserService userService;
    private final UserDetailsServiceImpl userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final String frontendUrl;
    private final ObjectMapper objectMapper;

    public OAuth2LoginSuccessHandler(
            UserService userService,
            UserDetailsServiceImpl userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtUtils jwtUtils,
            ObjectMapper objectMapper,
            @Value("${FRONTEND_URL}") String frontendUrl) {

        this.userService = userService;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.objectMapper = objectMapper;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        OidcUser oidcUser = (OidcUser) authentication.getPrincipal();

        String email = oidcUser.getEmail();
        String name = oidcUser.getAttribute("name");
        Boolean emailVerified = oidcUser.getEmailVerified();

        // Only allow verified Google email addresses.
        if (email == null || !Boolean.TRUE.equals(emailVerified)) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Google email is not verified."
            );
            return;
        }

        String googleSubject = oidcUser.getSubject();

// First, identify the Google account using its stable OIDC subject.
        User user = userService.findByGoogleSubject(googleSubject);

// If this Google account isn't linked yet, check the verified email.
        if (user == null) {

            user = userService.findByEmail(email);

            if (user != null) {

                // Prevent linking a Google identity already assigned elsewhere.
                if (user.getGoogleSubject() != null &&
                        !user.getGoogleSubject().equals(googleSubject)) {
                    response.sendError(
                            HttpServletResponse.SC_CONFLICT,
                            "This email is linked to another Google account."
                    );
                    return;
                }

                // Link the verified Google identity to the existing account.
                userService.linkGoogleAccount(user, googleSubject);
            }
        }

// Create a new account if neither lookup found a user.
        if (user == null) {

            user = new User();

            user.setEmail(email);
            user.setGoogleSubject(googleSubject);
            user.setActualName(name != null ? name : email);
            user.setUserName("google_" + UUID.randomUUID());

            user.setPassword(
                    passwordEncoder.encode(UUID.randomUUID().toString())
            );

            user.setRoles(Arrays.asList("USER"));
            user.setAuthProvider("GOOGLE");
            user.setSentimentAnalysis(true);

            userService.saveUser(user);
        }

        // Load the application's own user details.
        UserDetails userDetails =
                userDetailsService.loadUserByUsername(user.getUserName());

        // Generate the JournalApp JWT, not Google's ID token.
        Authentication journalAuthentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        String jwtToken =
                jwtUtils.generateToken(journalAuthentication);

        // Send the JWT to the frontend popup opener.
        // Extract and validate the frontend origin.
        URI frontendUri = URI.create(frontendUrl);

        if (frontendUri.getHost() == null ||
                frontendUri.getUserInfo() != null ||
                !("http".equalsIgnoreCase(frontendUri.getScheme()) ||
                        "https".equalsIgnoreCase(frontendUri.getScheme()))) {
            throw new IllegalStateException("Invalid FRONTEND_URL configuration");
        }

        String targetOrigin =
                frontendUri.getScheme() + "://" + frontendUri.getRawAuthority();

// Safely serialize Java values into JavaScript literals.
        String tokenJson = objectMapper.writeValueAsString(jwtToken);
        String targetOriginJson = objectMapper.writeValueAsString(targetOrigin);

// Send the JWT to the frontend popup opener.
        String htmlResponse =
                "<!DOCTYPE html>" +
                        "<html><body>" +
                        "<script>" +
                        "const token = " + tokenJson + ";" +
                        "const targetOrigin = " + targetOriginJson + ";" +
                        "if (window.opener && !window.opener.closed) {" +
                        "window.opener.postMessage({ token: token }, targetOrigin);" +
                        "}" +
                        "window.close();" +
                        "</script>" +
                        "</body></html>";

        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(htmlResponse);
    }
}
