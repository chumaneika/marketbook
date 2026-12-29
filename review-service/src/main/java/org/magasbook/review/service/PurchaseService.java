package org.magasbook.review.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.dto.kafka.OrderCompletedEvent;
import org.magasbook.review.service.persistence.ReviewPersistenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PurchaseService {
    private final ReviewPersistenceService reviewPersistenceService;

    @Transactional(readOnly = true)
    public boolean hasPurchasedProduct(UUID buyerId, UUID productId) {
        return reviewPersistenceService.hasPurchasedProduct(buyerId, productId);
    }

    @Transactional
    public void recordOrder(OrderCompletedEvent event) {
        reviewPersistenceService.recordPurchase(event.orderId(), event.userId(), event.productIds());
    }
}
