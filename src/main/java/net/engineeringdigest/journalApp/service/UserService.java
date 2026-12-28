package net.engineeringdigest.journalApp.service;



import lombok.extern.slf4j.Slf4j;
import net.engineeringdigest.journalApp.dto.PendingSignup;
import net.engineeringdigest.journalApp.entities.User;
import net.engineeringdigest.journalApp.exception.ResourceNotFoundException;
import net.engineeringdigest.journalApp.repository.UserRepository;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import net.engineeringdigest.journalApp.repository.JournalEntryRepository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class UserService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BrevoEmailService brevoEmailService;

    @Autowired
    private VerificationService verificationService;

    //instead use slf4j annotation on class//private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private static final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @Autowired
    private JournalEntryRepository journalEntryRepository;

    public void saveUser(User user) {

        userRepository.save(user);
    }
    public void saveNewUser(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRoles(Arrays.asList("USER"));
        user.setAuthProvider("LOCAL");
        userRepository.save(user);
    }


    public void createVerifiedUser(PendingSignup pendingSignup) {

        // Check again because another signup could have
        // registered the same username or email meanwhile.
        if (userRepository.existsByUserName(pendingSignup.getUserName())) {
            throw new IllegalStateException("Username is already registered");
        }

        if (userRepository.findByEmail(pendingSignup.getEmail()).isPresent()) {
            throw new IllegalStateException("Email is already registered");
        }

        User user = new User();

        user.setUserName(pendingSignup.getUserName());
        user.setActualName(pendingSignup.getActualName());
        user.setEmail(pendingSignup.getEmail());

        // Already BCrypt-encoded. Do not encode again.
        user.setPassword(pendingSignup.getPasswordHash());

        user.setSentimentAnalysis(pendingSignup.isSentimentAnalysis());
        user.setRoles(Arrays.asList("USER"));
        user.setAuthProvider("LOCAL");

        userRepository.save(user);
    }


    public void saveNewAdmin(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRoles(Arrays.asList("USER","ADMIN"));
        user.setAuthProvider("LOCAL");
        userRepository.save(user);
    }

    public List<User> getAll (){
            List<User> user= userRepository.findAll();
            return user;
        }

    public User  findByUserName(String username){
        return userRepository.findByUserName(username);
    }

    @Transactional
    public void deleteByUserName(String username) {

        User user = userRepository.findByUserName(username);

        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }

        if (user.getJournalEntries() != null
                && !user.getJournalEntries().isEmpty()) {

            journalEntryRepository.deleteAll(user.getJournalEntries());
        }

        userRepository.delete(user);
    }

    public User findByGoogleSubject(String googleSubject) {
        return userRepository.findByGoogleSubject(googleSubject)
                .orElse(null);
    }

    public void linkGoogleAccount(User user, String googleSubject) {
        user.setGoogleSubject(googleSubject);
        userRepository.save(user);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email).orElse(null);
    }


    public String recoverUsername(String email) {
        verificationService.checkForgotUsernameCooldown(email);
        String genericMessage =
                "If an account exists for this email, you will receive further instructions at this email address within 5 minutes.";

        User user = userRepository.findByEmail(email).orElse(null);

        // Unknown email: return the generic message.
        if (user == null) {
            return genericMessage;
        }

        // Google account: send Google sign-in instructions.
        if ("GOOGLE".equalsIgnoreCase(user.getAuthProvider())) {
            brevoEmailService.sendEmail(
                    email,
                    "Sign in to your JournalApp account",
                    "Your JournalApp account uses Google sign-in. "
                            + "Please sign in using Google."
            );

            return genericMessage;
        }

        // Local account: send the username.
        brevoEmailService.sendEmail(
                email,
                "Your JournalApp username",
                "Your JournalApp username is: " + user.getUserName()
        );

        return genericMessage;
    }


}
