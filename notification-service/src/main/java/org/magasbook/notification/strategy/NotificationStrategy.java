package org.magasbook.notification.strategy;

import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationEntity;

public interface NotificationStrategy {

    NotificationChannel getChannel();

    void send(NotificationEntity entity, String destination);

}
