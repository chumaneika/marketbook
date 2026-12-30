package org.magasbook.order.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.client.ProductClient;
import org.magasbook.order.client.ProductClient.ProductSnapshot;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.request.UpdateCartItemRequest;
import org.magasbook.order.dto.response.CartItemResponse;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.OrderResponse;
import org.magasbook.order.dto.response.OrderSummaryResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.exception.InvalidRequestException;
import org.magasbook.order.exception.PriceChangedException;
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

    public OrderResponse checkout(UUID ownerId, UUID orderId, String token) {
        return checkout(ownerId, orderId, token, false);
    }

    public void archiveOrder(UUID ownerId, UUID orderId, String token) {
        checkout(ownerId, orderId, token, true);
    }

    private OrderResponse checkout(UUID ownerId, UUID orderId, String token, boolean archive) {
        var items = snapshotItems(ownerId, orderId, StatusOrder.WAITING);
        if (items.isEmpty() || items.stream().anyMatch(item -> !item.available() || item.quantity() <= 0)) {
            throw new InvalidRequestException("Cart is empty or contains unavailable products");
        }
        var products = loadProducts(items, token);
        OrderResponse result = transactionTemplate.execute(status -> {
            OrderEntity cart = orderPersistenceService.getOwnedOrderForUpdate(ownerId, orderId);
            requireStatus(cart, StatusOrder.WAITING);
            // The buyer may have edited the cart during the catalog lookup.
            if (!Set.copyOf(items).equals(Set.copyOf(orderMapper.toCart(cart).items()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cart changed");
            }
            boolean priceChanged = false;
            for (OrderItemEntity item : cart.getOrderItems()) {
                var product = products.get(item.getProductUuid());
                priceChanged |= !item.getUnitPrice().equals(product.price());
                applyProduct(item, product, item.getQuantity());
            }
            cart.recalculateCost();
            if (!priceChanged) {
                cart.setPlacedAt(Instant.now());
                if (archive) {
                    finishOrder(cart);
                } else {
                    cart.setStatus(StatusOrder.PENDING);
                    orderPersistenceService.enqueueOrderStatus(cart);
                }
            }
            return orderMapper.toOrder(cart);
        });
        // Report the conflict after committing the updated cart for the buyer to review.
        if (result.status() == StatusOrder.WAITING) {
            throw new PriceChangedException();
        }
        return result;
    }

    private List<CartItemResponse> snapshotItems(UUID ownerId, UUID orderId, StatusOrder requiredStatus) {
        return transactionTemplate.execute(status -> {
            var order = orderPersistenceService.getOwnedOrder(ownerId, orderId);
            requireStatus(order, requiredStatus);
            return order.getOrderItems().stream().map(orderMapper::toItem).toList();
        });
    }

    private Map<UUID, ProductSnapshot> loadProducts(List<CartItemResponse> items, String token) {
        Map<UUID, ProductSnapshot> products = new HashMap<>();
        for (var item : items) {
            products.computeIfAbsent(item.productId(), id -> productClient.getProduct(id, token));
        }
        return products;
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
        cancel(order);
    }

    @Transactional
    public int cancelExpiredBatch(Instant cutoff, int batchSize) {
        var orders = orderPersistenceService.lockExpiredOrders(cutoff, batchSize);
        orders.forEach(this::cancel);
        return orders.size();
    }

    private void cancel(OrderEntity order) {
        order.setStatus(StatusOrder.CANCELLED);
        orderPersistenceService.enqueueOrderStatus(order);
    }

    @Transactional
    public void completeOrder(UUID orderId) {
        OrderEntity order = orderPersistenceService.getOrderForUpdate(orderId);
        requireStatus(order, StatusOrder.READY_FOR_PICKUP);
        finishOrder(order);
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

    public CartResponse repeatOrder(UUID ownerId, UUID orderId, String token) {
        var items = snapshotItems(ownerId, orderId, StatusOrder.COMPLETED).stream()
                .filter(item -> item.quantity() > 0).toList();
        if (items.isEmpty()) {
            throw new InvalidRequestException("Order has no products to repeat");
        }
        var products = loadProducts(items, token);
        return transactionTemplate.execute(status -> {
            for (UUID productId : products.keySet().stream().sorted().toList()) {
                if (!orderPersistenceService.lockProductAvailability(productId)) {
                    throw new InvalidRequestException("Product is out of stock");
                }
            }
            OrderEntity cart = orderPersistenceService.getOrCreateCartForUpdate(ownerId);
            for (var previous : items) {
                var item = cart.getOrAddItem(previous.productId());
                applyProduct(item, products.get(previous.productId()), (long) item.getQuantity() + previous.quantity());
            }
            cart.recalculateCost();
            return orderMapper.toCart(cart);
        });
    }

    private static void applyProduct(OrderItemEntity item, ProductSnapshot product, long quantity) {
        if (!"ACTIVE".equals(product.status()) || product.quantity() == null || product.quantity() < quantity) {
            throw new InvalidRequestException("Product is unavailable in the requested quantity");
        }
        setQuantity(item, quantity);
        item.setProductTitle(product.title());
        item.setProductAuthor(product.author());
        item.setProductPhoto(product.photo());
        item.setProductWeight(product.weight());
        item.setUnitPrice(product.price());
    }

    public CartResponse addItem(UUID ownerId, String token, AddCartItemRequest request) {
        ProductSnapshot product = productClient.getProduct(request.productId(), token);
        return transactionTemplate.execute(status -> storeItem(ownerId, product, request.quantity()));
    }

    private CartResponse storeItem(UUID ownerId, ProductSnapshot product, int quantity) {
        // Lock stock before the cart, in the same order as the Kafka handlers.
        if (!orderPersistenceService.lockProductAvailability(product.id())) {
            throw new InvalidRequestException("Product is out of stock");
        }
        OrderEntity order = orderPersistenceService.getOrCreateCartForUpdate(ownerId);
        OrderItemEntity orderItem = order.getOrAddItem(product.id());
        applyProduct(orderItem, product, (long) orderItem.getQuantity() + quantity);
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
