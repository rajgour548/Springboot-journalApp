package net.engineeringdigest.journalApp.exception;

public class VerificationCooldownException extends RuntimeException {

    public VerificationCooldownException(String message) {
        super(message);
    }
}