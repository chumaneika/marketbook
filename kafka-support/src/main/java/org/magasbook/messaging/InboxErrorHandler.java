package org.magasbook.messaging;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.TransactionException;
import org.springframework.util.backoff.FixedBackOff;

public class InboxErrorHandler extends DefaultErrorHandler {
    public InboxErrorHandler() {
        // Do not advance the offset during a database outage. Keep default handling for malformed records.
        setBackOffFunction((record, exception) -> {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof TransactionException || cause instanceof TransientDataAccessException
                        || cause instanceof DataAccessResourceFailureException) {
                    return new FixedBackOff(1000L, FixedBackOff.UNLIMITED_ATTEMPTS);
                }
            }
            return null;
        });
    }
}
