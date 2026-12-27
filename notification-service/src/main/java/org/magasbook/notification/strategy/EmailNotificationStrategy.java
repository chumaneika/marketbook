package org.magasbook.notification.strategy;

import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationEntity;

import org.springframework.stereotype.Component;

@Component
public class EmailNotificationStrategy implements NotificationStrategy {

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationEntity entity) {
        // Отправка через JavaMailSender
    }

}
