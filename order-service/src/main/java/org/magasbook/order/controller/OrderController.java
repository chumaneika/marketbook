package org.magasbook.order.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PutMapping("/archive-order/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveOrder(Principal principal, @PathVariable("id") UUID orderId) {
        orderService.archiveOrder(UUID.fromString(principal.getName()), orderId);
    }

    @PutMapping("/clean-cart/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cleanCart(Principal principal, @PathVariable("id") UUID orderId) {
        orderService.cleanCart(UUID.fromString(principal.getName()), orderId);
    }

    @GetMapping("/get-cart/{id}")
    public List<ProductSummaryResponse> getProductsCurrentCart(Principal principal, @PathVariable("id") UUID userId) {
        return orderService.getProductsCurrentCart(UUID.fromString(principal.getName()), userId);
    }

    @GetMapping("/cart")
    public CartResponse getCart(Principal principal) {
        return orderService.getCart(UUID.fromString(principal.getName()));
    }

    @PostMapping("/cart/items")
    public CartResponse addItem(BearerTokenAuthentication caller, @Valid @RequestBody AddCartItemRequest request) {
        return orderService.addItem(UUID.fromString(caller.getName()), caller.getToken().getTokenValue(), request);
    }
}
