package com.querymanagement.exception;

/** Thrown when someone tries to register with an email that is already in use. */
public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String email) {
        super("An account with email " + email + " already exists");
    }
}
