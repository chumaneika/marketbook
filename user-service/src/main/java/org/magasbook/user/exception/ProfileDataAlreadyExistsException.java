package org.magasbook.user.exception;

public class ProfileDataAlreadyExistsException extends RuntimeException {
    public ProfileDataAlreadyExistsException(Throwable cause) {
        super("Profile, nickname or email already exists", cause);
    }
}
