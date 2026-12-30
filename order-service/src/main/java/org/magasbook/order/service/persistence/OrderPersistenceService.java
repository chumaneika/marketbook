package org.magasbook.order.service.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.magasbook.order.dto.kafka.OrderStatusEvent;
import org.magasbook.order.exception.ResourceNotFoundException;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.StatusOrder;
import org.magasbook.order.repository.OrderRepository;
import org.magasbook.order.repository.OutboxEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class OrderPersistenceService {
    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;

    public List<OrderEntity> lockExpiredOrders(Instant cutoff, int batchSize) {
        return orderRepository.lockExpiredOrders(cutoff, batchSize);
    }

    public void enqueueOrderCompleted(OrderCompletedEvent event) {
        outboxEventRepository.enqueue(event);
    }

    public void enqueueOrderStatus(OrderEntity order) {
        String eventType = switch (order.getStatus()) {
            case PENDING -> "order.created";
            case CONFIRMED -> "order.confirmed";
            case READY_FOR_PICKUP -> "order.ready-for-pickup";
            case CANCELLED -> "order.cancelled";
            default -> throw new IllegalArgumentException("Unexpected order status " + order.getStatus());
        };
        outboxEventRepository.enqueue(order.getUuid(), eventType,
                new OrderStatusEvent(order.getUuid(), order.getUserUuid()));
    }

    public List<OrderEntity> lockCartsForStockChange(UUID productId, Long version, boolean available) {
        // Legacy events are accepted until the first versioned update for this product.
        if (orderRepository.acceptStockVersion(productId, version == null ? 0L : version, available) == 0) {
            return List.of();
        }
        return orderRepository.findCartsContainingProductForUpdate(StatusOrder.WAITING, productId);
    }

    public boolean lockProductAvailability(UUID productId) {
        orderRepository.ensureStockVersion(productId);
        return orderRepository.lockAvailability(productId);
    }

    public OrderEntity getOrCreateCartForUpdate(UUID ownerId) {
        orderRepository.ensureWaitingCart(UUID.randomUUID(), ownerId);
        return getWaitingCart(ownerId);
    }

    public OrderEntity getWaitingCart(UUID ownerId) {
        return orderRepository.findByUserUuidAndStatus(ownerId, StatusOrder.WAITING)
                .orElseThrow(() -> new ResourceNotFoundException("Current cart not found"));
    }

    public OrderEntity getOwnedOrderForUpdate(UUID ownerId, UUID orderId) {
        return orderRepository.findForUpdateByUuidAndUserUuid(orderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public OrderEntity getOwnedOrder(UUID ownerId, UUID orderId) {
        return orderRepository.findByUuidAndUserUuid(orderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public OrderEntity getOrderForUpdate(UUID orderId) {
        return orderRepository.findForUpdateByUuid(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public Page<OrderEntity> getOrderHistory(UUID ownerId, Pageable pageable) {
        return orderRepository.findOrderHistory(ownerId, pageable);
    }

    public Page<OrderEntity> getOrdersByStatus(StatusOrder status, Pageable pageable) {
        return orderRepository.findByStatus(status, pageable);
    }
}
