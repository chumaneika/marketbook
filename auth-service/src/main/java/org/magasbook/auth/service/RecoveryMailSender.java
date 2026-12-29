package org.magasbook.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Component
public class RecoveryMailSender {
    private final JavaMailSender mailSender;
    private final String from;
    private final boolean configured;

    public RecoveryMailSender(JavaMailSender mailSender, @Value("${app.recovery.enabled}") boolean enabled,
            @Value("${spring.mail.host}") String host, @Value("${app.recovery.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
        this.configured = enabled && !host.isBlank() && !from.isBlank();
    }

    void requireConfigured() {
        if (!configured) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Recovery email is disabled");
        }
    }

    // Keep credentials out of Kafka, notification history and application logs.
    record Mail(String email, String subject, String token) {
        @Override
        public String toString() {
            return "RecoveryMail";
        }
    }

    @Async
    @TransactionalEventListener
    public void send(Mail mail) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(mail.email());
        message.setSubject(mail.subject());
        message.setText("Одноразовый код MagasBook действует 15 минут. Никому его не сообщайте.\n\n" + mail.token());
        try {
            mailSender.send(message);
        } catch (MailException failure) {
            log.warn("Recovery mail delivery failed ({})", failure.getClass().getSimpleName());
        }
    }
}
