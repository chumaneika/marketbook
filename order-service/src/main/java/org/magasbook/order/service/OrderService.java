package org.magasbook.order.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.client.ProductClient;
import org.magasbook.order.client.ProductClient.ProductSnapshot;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.exception.InvalidRequestException;
import org.magasbook.order.mapper.OrderMapper;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.OrderItemEntity;
import org.magasbook.order.model.StatusOrder;
import org.magasbook.order.service.persistence.OrderPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderPersistenceService orderPersistenceService;
    private final ProductClient productClient;
    private final OrderMapper orderMapper;
    private final TransactionTemplate transactionTemplate;

    @Transactional
    public void archiveOrder(UUID ownerId, UUID orderId) {
        OrderEntity order = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        requireWaiting(order);
        order.setStatus(StatusOrder.COMPLETED);
        List<UUID> productIds = order.getOrderItems().stream()
                .filter(orderItem -> orderItem.getQuantity() > 0)
                .map(OrderItemEntity::getProductUuid)
                .toList();
        orderPersistenceService.enqueueOrderCompleted(new OrderCompletedEvent(orderId, ownerId, productIds));
    }

    @Transactional
    public void markProductOutOfStock(UUID productId, Long version) {
        updateCartProductAvailability(productId, false, version);
    }

    @Transactional
    public void markProductBackInStock(UUID productId, Long version) {
        updateCartProductAvailability(productId, true, version);
    }

    private void updateCartProductAvailability(UUID productId, boolean available, Long version) {
        var waitingCarts = orderPersistenceService.lockCartsForStockChange(productId, version, available);
        for (OrderEntity cart : waitingCarts) {
            for (OrderItemEntity cartItem : cart.getOrderItems()) {
                if (productId.equals(cartItem.getProductUuid())) {
                    cartItem.setAvailable(available);
                    if (!available) {
                        cartItem.setQuantity(0);
                    }
                }
            }
            if (!available) {
                recalculateCost(cart);
            }
        }
    }

    @Transactional
    public void cleanCart(UUID ownerId, UUID orderId) {
        OrderEntity order = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        requireWaiting(order);
        order.getOrderItems().clear();
        order.setCost(0L);
    }

    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> getProductsCurrentCart(UUID callerId, UUID userId) {
        if (!callerId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the cart owner can access it");
        }
        return orderPersistenceService.getWaitingCart(userId).getOrderItems().stream()
                .map(orderMapper::toProductSummary).toList();
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(UUID ownerId) {
        return orderMapper.toCart(orderPersistenceService.getWaitingCart(ownerId));
    }

    public CartResponse addItem(UUID ownerId, String token, AddCartItemRequest request) {
        ProductSnapshot product = productClient.getProduct(request.productId(), token);
        if (!"ACTIVE".equals(product.status())) {
            throw new InvalidRequestException("Product is not active");
        }
        if (product.quantity() != null && product.quantity() == 0) {
            throw new InvalidRequestException("Product is out of stock");
        }
        return transactionTemplate.execute(status -> storeItem(ownerId, product, request.quantity()));
    }

    private CartResponse storeItem(UUID ownerId, ProductSnapshot product, int quantity) {
        // Lock stock before the cart, in the same order as the Kafka handlers.
        if (!orderPersistenceService.lockProductAvailability(product.id())) {
            throw new InvalidRequestException("Product is out of stock");
        }
        OrderEntity order = orderPersistenceService.getOrCreateCartForUpdate(ownerId);
        OrderItemEntity orderItem = order.getOrderItems().stream()
                .filter(candidate -> product.id().equals(candidate.getProductUuid()))
                .findFirst().orElseGet(() -> newItem(order, product.id()));
        if (!orderItem.isAvailable()) {
            throw new InvalidRequestException("Product is out of stock");
        }
        long updatedQuantity = (long) orderItem.getQuantity() + quantity;
        if (updatedQuantity > AddCartItemRequest.MAX_QUANTITY) {
            throw new InvalidRequestException("Cart item quantity exceeds the maximum");
        }
        orderItem.setQuantity((int) updatedQuantity);
        orderItem.setProductTitle(product.title());
        orderItem.setProductAuthor(product.author());
        orderItem.setProductPhoto(product.photo());
        orderItem.setProductWeight(product.weight());
        orderItem.setUnitPrice(product.price());
        recalculateCost(order);
        return orderMapper.toCart(order);
    }

    private static void recalculateCost(OrderEntity order) {
        order.setCost(order.getOrderItems().stream()
                .mapToLong(cartItem -> (long) cartItem.getQuantity() * cartItem.getUnitPrice())
                .reduce(0L, Math::addExact));
    }

    private static OrderItemEntity newItem(OrderEntity order, UUID productId) {
        var orderItem = new OrderItemEntity();
        orderItem.setOrder(order);
        orderItem.setProductUuid(productId);
        orderItem.setQuantity(0);
        order.getOrderItems().add(orderItem);
        return orderItem;
    }

    private static void requireWaiting(OrderEntity order) {
        if (order.getStatus() != StatusOrder.WAITING) {
            throw new InvalidRequestException("Order is already completed");
        }
    }
}
