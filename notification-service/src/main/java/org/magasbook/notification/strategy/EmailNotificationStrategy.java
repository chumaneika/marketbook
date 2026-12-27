package org.magasbook.notification.strategy;

import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
@ConditionalOnProperty(name = "app.email.enabled", havingValue = "true")
public class EmailNotificationStrategy implements NotificationStrategy {
    private final JavaMailSender mailSender;
    private final String from;

    public EmailNotificationStrategy(JavaMailSender mailSender, MailProperties mail,
                                     @Value("${app.email.from}") String from) {
        Assert.hasText(mail.getHost(), "SMTP_HOST is required for email delivery");
        Assert.hasText(from, "Set SMTP_FROM or SMTP_USERNAME for email delivery");
        if (Boolean.parseBoolean(mail.getProperties().get("mail.smtp.auth"))) {
            Assert.hasText(mail.getUsername(), "SMTP_USERNAME is required for SMTP authentication");
            Assert.hasText(mail.getPassword(), "SMTP_PASSWORD is required for SMTP authentication");
        }
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationEntity entity, String recipient) {
        mailSender.send(message -> {
            var helper = new MimeMessageHelper(message, "UTF-8");
            helper.setValidateAddresses(true);
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(entity.getTitle());
            helper.setText(entity.getMessage());
        });
    }
}
