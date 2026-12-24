package org.magasbook.order.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.client.ProductClient;
import org.magasbook.order.client.ProductClient.ProductSnapshot;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.exception.InvalidRequestException;
import org.magasbook.order.exception.ResourceNotFoundException;
import org.magasbook.order.mapper.OrderMapper;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.OrderItemEntity;
import org.magasbook.order.model.StatusOrder;
import org.magasbook.order.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orders;
    private final ProductClient products;
    private final OrderMapper mapper;
    private final TransactionTemplate transactions;

    @Transactional
    public void archiveOrder(UUID owner, UUID id) {
        OrderEntity order = ownedOrderForUpdate(owner, id);
        requireWaiting(order);
        order.setStatus(StatusOrder.COMPLETED);
    }

    @Transactional
    public void cleanCart(UUID owner, UUID id) {
        OrderEntity order = ownedOrderForUpdate(owner, id);
        requireWaiting(order);
        order.getOrderItems().clear();
        order.setCost(0L);
    }

    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> getProductsCurrentCart(UUID caller, UUID userId) {
        if (!caller.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the cart owner can access it");
        }
        return waitingCart(userId).getOrderItems().stream().map(mapper::toProductSummary).toList();
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(UUID owner) {
        return mapper.toCart(waitingCart(owner));
    }

    public CartResponse addItem(UUID owner, String token, AddCartItemRequest request) {
        ProductSnapshot product = products.getProduct(request.productId(), token);
        if (!"ACTIVE".equals(product.status())) {
            throw new InvalidRequestException("Product is not active");
        }
        return transactions.execute(status -> storeItem(owner, product, request.quantity()));
    }

    private CartResponse storeItem(UUID owner, ProductSnapshot product, int quantity) {
        orders.ensureWaitingCart(UUID.randomUUID(), owner);
        OrderEntity order = waitingCart(owner);
        OrderItemEntity item = order.getOrderItems().stream()
                .filter(candidate -> product.id().equals(candidate.getProductUuid()))
                .findFirst().orElseGet(() -> newItem(order, product.id()));
        long updatedQuantity = (long) item.getQuantity() + quantity;
        if (updatedQuantity > AddCartItemRequest.MAX_QUANTITY) {
            throw new InvalidRequestException("Cart item quantity exceeds the maximum");
        }
        item.setQuantity((int) updatedQuantity);
        item.setProductTitle(product.title());
        item.setProductAuthor(product.author());
        item.setProductPhoto(product.photo());
        item.setProductWeight(product.weight());
        item.setUnitPrice(product.price());
        order.setCost(order.getOrderItems().stream()
                .mapToLong(line -> (long) line.getQuantity() * line.getUnitPrice()).reduce(0L, Math::addExact));
        return mapper.toCart(order);
    }

    private static OrderItemEntity newItem(OrderEntity order, UUID productId) {
        var item = new OrderItemEntity();
        item.setOrder(order);
        item.setProductUuid(productId);
        item.setQuantity(0);
        order.getOrderItems().add(item);
        return item;
    }

    private OrderEntity waitingCart(UUID owner) {
        return orders.findByUserUuidAndStatus(owner, StatusOrder.WAITING)
                .orElseThrow(() -> new ResourceNotFoundException("Current cart not found"));
    }

    private OrderEntity ownedOrderForUpdate(UUID owner, UUID id) {
        return orders.findForUpdateByUuidAndUserUuid(id, owner)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private static void requireWaiting(OrderEntity order) {
        if (order.getStatus() != StatusOrder.WAITING) {
            throw new InvalidRequestException("Order is already completed");
        }
    }
}
