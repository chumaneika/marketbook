package org.magasbook.product.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.ReserveProductRequest;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.ProductReservationEntity;
import org.magasbook.product.model.ReservationStatus;
import org.magasbook.product.model.ReservedProduct;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.service.persistence.ProductPersistenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductReservationService {
    private final ProductPersistenceService productPersistenceService;

    @Transactional
    public void reserveProducts(UUID orderId, List<ReserveProductRequest> requests) {
        if (orderId == null || requests == null || requests.isEmpty()) {
            throw new InvalidRequestException("Order and products are required");
        }
        Map<UUID, ReservedProduct> items = new HashMap<>();
        for (var request : requests) {
            if (request == null || request.productId() == null || request.quantity() <= 0 || request.unitPrice() < 0) {
                throw new InvalidRequestException("Invalid reservation item");
            }
            var item = new ReservedProduct(request.quantity(), request.unitPrice());
            if (items.putIfAbsent(request.productId(), item) != null) {
                throw new InvalidRequestException("Duplicate product in reservation");
            }
        }

        var reservation = productPersistenceService.getOrCreateReservationForUpdate(orderId);
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            throw new InvalidRequestException("Reservation has already been released");
        }
        if (!reservation.getItems().isEmpty()) {
            if (!reservation.getItems().equals(items)) {
                throw new InvalidRequestException("Order already has a different reservation");
            }
            return;
        }

        for (ProductEntity product : productPersistenceService.getProductsForUpdate(items.keySet())) {
            ReservedProduct item = items.get(product.getUuid());
            if (product.getStatus() != StatusProduct.ACTIVE || product.getQuantity() < item.quantity()) {
                throw new InvalidRequestException("Insufficient stock for " + product.getUuid());
            }
            if (product.getPrice() != item.unitPrice()) {
                throw new InvalidRequestException("Price changed for " + product.getUuid());
            }
            product.setQuantity(product.getQuantity() - item.quantity());
        }
        reservation.getItems().putAll(items);
    }

    @Transactional
    public void releaseReservation(UUID orderId) {
        ProductReservationEntity reservation = productPersistenceService.getReservationForUpdate(orderId);
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return;
        }
        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            throw new InvalidRequestException("Confirmed reservation cannot be released");
        }
        release(reservation);
    }

    @Transactional
    public void releaseCancelledOrder(UUID orderId) {
        // Record cancellation even if a concurrent reservation request has not arrived yet.
        var reservation = productPersistenceService.getOrCreateReservationForUpdate(orderId);
        if (reservation.getStatus() == ReservationStatus.RESERVED) {
            release(reservation);
        }
    }

    private void release(ProductReservationEntity reservation) {
        reservation.setStatus(ReservationStatus.RELEASED);
        Map<UUID, ReservedProduct> items = reservation.getItems();
        if (items.isEmpty()) {
            return;
        }
        for (ProductEntity product : productPersistenceService.getProductsForUpdate(items.keySet())) {
            ReservedProduct item = items.get(product.getUuid());
            product.setQuantity(Math.addExact(product.getQuantity(), item.quantity()));
        }
    }

    @Transactional
    public void confirmReservation(UUID orderId) {
        ProductReservationEntity reservation = productPersistenceService.getReservationForUpdate(orderId);
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            throw new InvalidRequestException("Released reservation cannot be confirmed");
        }
        // Available stock was already reduced when the products were reserved.
        reservation.setStatus(ReservationStatus.CONFIRMED);
    }
}
