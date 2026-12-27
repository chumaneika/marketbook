CREATE INDEX pending_deliveries_by_channel
    ON notification_deliveries (channel, next_attempt_at NULLS FIRST, id)
    WHERE status = 'PENDING';

DROP INDEX pending_email_deliveries;
