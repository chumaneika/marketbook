package org.magasbook.notification.factory;

import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.strategy.NotificationStrategy;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class NotificationFactory {

    private final Map<NotificationChannel,
                NotificationStrategy> strategies;

    public NotificationFactory(
            List<NotificationStrategy> strategies) {

        this.strategies = strategies.stream()
                .collect(Collectors.toMap(
                        NotificationStrategy::getChannel,
                        Function.identity()
                ));
    }

    public NotificationStrategy getStrategy(
            NotificationChannel channel) {

        var strategy = strategies.get(channel);

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Unsupported channel: " + channel
            );
        }

        return strategy;
    }
}
