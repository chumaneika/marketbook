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
    private final JavaMailSender javaMailSender;
    private final String from;

    public EmailNotificationStrategy(JavaMailSender javaMailSender, MailProperties mailProperties,
                                     @Value("${app.email.from}") String from) {
        Assert.hasText(mailProperties.getHost(), "SMTP_HOST is required for email delivery");
        Assert.hasText(from, "Set SMTP_FROM or SMTP_USERNAME for email delivery");
        if (Boolean.parseBoolean(mailProperties.getProperties().get("mail.smtp.auth"))) {
            Assert.hasText(mailProperties.getUsername(), "SMTP_USERNAME is required for SMTP authentication");
            Assert.hasText(mailProperties.getPassword(), "SMTP_PASSWORD is required for SMTP authentication");
        }
        this.javaMailSender = javaMailSender;
        this.from = from;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationEntity entity, String recipient) {
        javaMailSender.send(message -> {
            var helper = new MimeMessageHelper(message, "UTF-8");
            helper.setValidateAddresses(true);
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(entity.getTitle());
            helper.setText(entity.getMessage());
        });
    }
}
