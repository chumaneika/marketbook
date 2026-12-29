package org.magasbook.order.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.client.ProductClient;
import org.magasbook.order.client.ProductClient.ProductSnapshot;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.request.UpdateCartItemRequest;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.OrderResponse;
import org.magasbook.order.dto.response.OrderSummaryResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.exception.InvalidRequestException;
import org.magasbook.order.mapper.OrderMapper;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.OrderItemEntity;
import org.magasbook.order.model.StatusOrder;
import org.magasbook.order.service.persistence.OrderPersistenceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID ownerId, UUID orderId) {
        return orderMapper.toOrder(orderPersistenceService.getOwnedOrder(ownerId, orderId));
    }

    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getMyOrders(UUID ownerId, Pageable pageable) {
        return orderPersistenceService.getOrderHistory(ownerId, pageable).map(orderMapper::toOrderSummary);
    }

    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getOrdersByStatus(StatusOrder status, Pageable pageable) {
        if (status == null || status == StatusOrder.WAITING) {
            throw new InvalidRequestException("Select an order status");
        }
        return orderPersistenceService.getOrdersByStatus(status, pageable).map(orderMapper::toOrderSummary);
    }

    @Transactional
    public OrderResponse checkout(UUID ownerId, UUID orderId) {
        OrderEntity cart = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        prepareCheckout(cart);
        cart.setStatus(StatusOrder.PENDING);
        orderPersistenceService.enqueueOrderStatus(cart);
        return orderMapper.toOrder(cart);
    }

    @Transactional
    public void confirmOrder(UUID orderId) {
        OrderEntity order = orderPersistenceService.getOrderForUpdate(orderId);
        requireStatus(order, StatusOrder.PENDING);
        order.setStatus(StatusOrder.CONFIRMED);
        orderPersistenceService.enqueueOrderStatus(order);
    }

    @Transactional
    public void startProcessing(UUID orderId) {
        OrderEntity order = orderPersistenceService.getOrderForUpdate(orderId);
        requireStatus(order, StatusOrder.CONFIRMED);
        order.setStatus(StatusOrder.PROCESSING);
    }

    @Transactional
    public void markReadyForPickup(UUID orderId) {
        OrderEntity order = orderPersistenceService.getOrderForUpdate(orderId);
        requireStatus(order, StatusOrder.PROCESSING);
        order.setStatus(StatusOrder.READY_FOR_PICKUP);
        orderPersistenceService.enqueueOrderStatus(order);
    }

    @Transactional
    public void cancelOrder(UUID ownerId, UUID orderId) {
        OrderEntity order = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        if (order.getStatus() == StatusOrder.WAITING || order.getStatus() == StatusOrder.COMPLETED
                || order.getStatus() == StatusOrder.CANCELLED) {
            throw new InvalidRequestException("Order cannot be cancelled");
        }
        order.setStatus(StatusOrder.CANCELLED);
        orderPersistenceService.enqueueOrderStatus(order);
    }

    @Transactional
    public void completeOrder(UUID orderId) {
        OrderEntity order = orderPersistenceService.getOrderForUpdate(orderId);
        requireStatus(order, StatusOrder.READY_FOR_PICKUP);
        finishOrder(order);
    }

    // Keep the existing single-step checkout for callers of archiveOrder.
    @Transactional
    public void archiveOrder(UUID ownerId, UUID orderId) {
        OrderEntity order = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        prepareCheckout(order);
        finishOrder(order);
    }

    private static void prepareCheckout(OrderEntity cart) {
        requireStatus(cart, StatusOrder.WAITING);
        if (cart.getOrderItems().isEmpty()) {
            throw new InvalidRequestException("Cart is empty");
        }
        for (OrderItemEntity item : cart.getOrderItems()) {
            if (!item.isAvailable() || item.getQuantity() <= 0) {
                throw new InvalidRequestException("Cart contains unavailable products");
            }
        }
        cart.recalculateCost();
        cart.setPlacedAt(Instant.now());
    }

    private void finishOrder(OrderEntity order) {
        order.setStatus(StatusOrder.COMPLETED);
        List<UUID> productIds = order.getOrderItems().stream()
                .map(OrderItemEntity::getProductUuid)
                .toList();
        orderPersistenceService.enqueueOrderCompleted(
                new OrderCompletedEvent(order.getUuid(), order.getUserUuid(), productIds));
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
                cart.recalculateCost();
            }
        }
    }

    @Transactional
    public void cleanCart(UUID ownerId, UUID orderId) {
        OrderEntity order = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        requireStatus(order, StatusOrder.WAITING);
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

    @Transactional
    public CartResponse updateItemQuantity(UUID ownerId, UUID orderId, UpdateCartItemRequest request) {
        OrderEntity cart = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        requireStatus(cart, StatusOrder.WAITING);
        OrderItemEntity item = cart.getItem(request.itemId());
        setQuantity(item, request.quantity());
        cart.recalculateCost();
        return orderMapper.toCart(cart);
    }

    @Transactional
    public CartResponse removeItem(UUID ownerId, UUID orderId, UUID itemId) {
        OrderEntity cart = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
        requireStatus(cart, StatusOrder.WAITING);
        OrderItemEntity item = cart.getItem(itemId);
        cart.getOrderItems().remove(item);
        cart.recalculateCost();
        return orderMapper.toCart(cart);
    }

    @Transactional
    public CartResponse repeatOrder(UUID ownerId, UUID orderId) {
        OrderEntity previous = orderPersistenceService.getOwnedOrder(ownerId, orderId);
        requireStatus(previous, StatusOrder.COMPLETED);
        List<OrderItemEntity> items = previous.getOrderItems().stream()
                .filter(item -> item.getQuantity() > 0)
                .toList();
        if (items.isEmpty()) {
            throw new InvalidRequestException("Order has no products to repeat");
        }
        List<UUID> productIds = items.stream().map(OrderItemEntity::getProductUuid).sorted().toList();
        for (UUID productId : productIds) {
            if (!orderPersistenceService.lockProductAvailability(productId)) {
                throw new InvalidRequestException("Product is out of stock");
            }
        }
        OrderEntity cart = orderPersistenceService.getOrCreateCartForUpdate(ownerId);
        for (OrderItemEntity previousItem : items) {
            OrderItemEntity item = cart.getOrAddItem(previousItem.getProductUuid());
            // Keep the current cart price when the same book is already there.
            if (item.getUnitPrice() == null) {
                item.setProductTitle(previousItem.getProductTitle());
                item.setProductAuthor(previousItem.getProductAuthor());
                item.setProductPhoto(previousItem.getProductPhoto());
                item.setProductWeight(previousItem.getProductWeight());
                item.setUnitPrice(previousItem.getUnitPrice());
            }
            setQuantity(item, (long) item.getQuantity() + previousItem.getQuantity());
        }
        cart.recalculateCost();
        return orderMapper.toCart(cart);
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
        OrderItemEntity orderItem = order.getOrAddItem(product.id());
        setQuantity(orderItem, (long) orderItem.getQuantity() + quantity);
        orderItem.setProductTitle(product.title());
        orderItem.setProductAuthor(product.author());
        orderItem.setProductPhoto(product.photo());
        orderItem.setProductWeight(product.weight());
        orderItem.setUnitPrice(product.price());
        order.recalculateCost();
        return orderMapper.toCart(order);
    }

    private static void setQuantity(OrderItemEntity item, long quantity) {
        if (!item.isAvailable()) {
            throw new InvalidRequestException("Product is out of stock");
        }
        if (quantity < 1 || quantity > AddCartItemRequest.MAX_QUANTITY) {
            throw new InvalidRequestException("Invalid cart item quantity");
        }
        item.setQuantity((int) quantity);
    }

    private static void requireStatus(OrderEntity order, StatusOrder expected) {
        if (order.getStatus() != expected) {
            throw new InvalidRequestException("Expected " + expected + " but order is " + order.getStatus());
        }
    }
}
