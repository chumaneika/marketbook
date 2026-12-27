package org.magasbook.notification.exception;

public class NotificationDeliveryException extends RuntimeException {
    private final int retryAfterSeconds;

    public NotificationDeliveryException(Throwable cause) {
        super(cause.getClass().getSimpleName(), cause);
        retryAfterSeconds = 0;
    }

    public NotificationDeliveryException(String message, int retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
