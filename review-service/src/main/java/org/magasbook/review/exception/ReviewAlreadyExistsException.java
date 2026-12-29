package org.magasbook.review.exception;

public class ReviewAlreadyExistsException extends RuntimeException {
    public ReviewAlreadyExistsException(Throwable cause) {
        super("You have already reviewed this product", cause);
    }
}
