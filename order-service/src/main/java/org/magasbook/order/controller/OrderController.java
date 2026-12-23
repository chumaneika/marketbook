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
    private final OrderService orders;

    @PutMapping("/archive-order/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveOrder(Principal principal, @PathVariable UUID id) {
        orders.archiveOrder(UUID.fromString(principal.getName()), id);
    }

    @PutMapping("/clean-cart/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cleanCart(Principal principal, @PathVariable UUID id) {
        orders.cleanCart(UUID.fromString(principal.getName()), id);
    }

    @GetMapping("/get-cart/{id}")
    public List<ProductSummaryResponse> getProductsCurrentCart(Principal principal, @PathVariable UUID id) {
        return orders.getProductsCurrentCart(UUID.fromString(principal.getName()), id);
    }

    @GetMapping("/cart")
    public CartResponse getCart(Principal principal) {
        return orders.getCart(UUID.fromString(principal.getName()));
    }

    @PostMapping("/cart/items")
    public CartResponse addItem(BearerTokenAuthentication caller, @Valid @RequestBody AddCartItemRequest request) {
        return orders.addItem(UUID.fromString(caller.getName()), caller.getToken().getTokenValue(), request);
    }
}
