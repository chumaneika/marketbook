package org.magasbook.order.scheduler;

import java.time.Duration;
import java.time.Instant;

import org.magasbook.order.service.OrderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpirationScheduler {
    private static final int BATCH_SIZE = 100;
    private final OrderService orderService;
    private final Duration pendingTimeout;

    public OrderExpirationScheduler(OrderService orderService,
            @Value("${app.orders.pending-timeout}") Duration pendingTimeout) {
        if (!pendingTimeout.isPositive()) {
            throw new IllegalArgumentException("Pending order timeout must be positive");
        }
        this.orderService = orderService;
        this.pendingTimeout = pendingTimeout;
    }

    @Scheduled(scheduler = "orderScheduler", fixedDelayString = "${app.orders.expiration-poll-delay}")
    public void cancelExpiredOrders() {
        Instant cutoff = Instant.now().minus(pendingTimeout);
        int cancelled;
        do {
            cancelled = orderService.cancelExpiredBatch(cutoff, BATCH_SIZE);
        } while (cancelled == BATCH_SIZE);
    }
}
