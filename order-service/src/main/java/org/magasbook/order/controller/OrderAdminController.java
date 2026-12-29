package org.magasbook.order.controller;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.response.OrderResponse;
import org.magasbook.order.dto.response.OrderSummaryResponse;
import org.magasbook.order.model.StatusOrder;
import org.magasbook.order.service.OrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
@RequiredArgsConstructor
public class OrderAdminController {
    private final OrderService orderService;

    @GetMapping
    public PagedModel<OrderSummaryResponse> getOrdersByStatus(@RequestParam StatusOrder status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(orderService.getOrdersByStatus(status, PageRequest.of(page, size)));
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrderDetails(@PathVariable UUID orderId, @RequestParam UUID userId) {
        return orderService.getOrder(userId, orderId);
    }

    @PutMapping("/{orderId}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmOrder(@PathVariable UUID orderId) {
        orderService.confirmOrder(orderId);
    }

    @PutMapping("/{orderId}/start-processing")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void startProcessing(@PathVariable UUID orderId) {
        orderService.startProcessing(orderId);
    }

    @PutMapping("/{orderId}/ready-for-pickup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markReadyForPickup(@PathVariable UUID orderId) {
        orderService.markReadyForPickup(orderId);
    }

    @PutMapping("/{orderId}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeOrder(@PathVariable UUID orderId) {
        orderService.completeOrder(orderId);
    }
}
