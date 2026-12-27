ALTER TABLE notification_deliveries ADD COLUMN next_attempt_at TIMESTAMP;

CREATE INDEX pending_email_deliveries ON notification_deliveries (next_attempt_at NULLS FIRST, id)
    WHERE channel = 'EMAIL' AND status = 'PENDING';
