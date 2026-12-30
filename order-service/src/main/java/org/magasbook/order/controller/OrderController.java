package org.magasbook.order.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.request.AddCartItemRequest;
import org.magasbook.order.dto.request.UpdateCartItemRequest;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.OrderResponse;
import org.magasbook.order.dto.response.OrderSummaryResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.service.OrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @Operation(tags = "Мои заказы", summary = "Получить историю заказов")
    @GetMapping
    public PagedModel<OrderSummaryResponse> getMyOrders(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(orderService.getMyOrders(UUID.fromString(principal.getName()),
                PageRequest.of(page, size)));
    }

    @Operation(tags = "Мои заказы", summary = "Получить свой заказ")
    @GetMapping("/{orderId}")
    public OrderResponse getOrder(Principal principal, @PathVariable UUID orderId) {
        return orderService.getOrder(UUID.fromString(principal.getName()), orderId);
    }

    @Operation(tags = "Мои заказы", summary = "Оформить корзину",
            description = "Проверяет цены и наличие. При изменении цены обновляет корзину и возвращает 409."
                    + " После проверки суммы повторите запрос. Резерв оформляется отдельно.")
    @PutMapping("/{orderId}/checkout")
    public OrderResponse checkout(BearerTokenAuthentication caller, @PathVariable UUID orderId) {
        return orderService.checkout(UUID.fromString(caller.getName()), orderId, caller.getToken().getTokenValue());
    }

    @Operation(tags = "Мои заказы", summary = "Отменить свой заказ",
            description = "Доступно до завершения заказа. Каталог освободит активный резерв по событию отмены.")
    @PutMapping("/{orderId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelOrder(Principal principal, @PathVariable UUID orderId) {
        orderService.cancelOrder(UUID.fromString(principal.getName()), orderId);
    }

    @Operation(tags = "Мои заказы", summary = "Повторить завершённый заказ",
            description = "Добавляет книги в корзину по актуальным ценам каталога.")
    @PostMapping("/{orderId}/repeat")
    public CartResponse repeatOrder(BearerTokenAuthentication caller, @PathVariable UUID orderId) {
        return orderService.repeatOrder(UUID.fromString(caller.getName()), orderId, caller.getToken().getTokenValue());
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @Operation(tags = "Обработка заказов", summary = "Завершить собственную корзину за один шаг",
            description = "Только ADMIN и SENIOR_ADMIN. Старый маршрут без резервирования. Для обычного оформления"
                    + " используйте checkout.")
    @PutMapping("/archive-order/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveOrder(BearerTokenAuthentication caller, @PathVariable("id") UUID orderId) {
        orderService.archiveOrder(UUID.fromString(caller.getName()), orderId, caller.getToken().getTokenValue());
    }

    @Operation(tags = "Корзина", summary = "Очистить корзину",
            description = "В id укажите UUID корзины.")
    @PutMapping("/clean-cart/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cleanCart(Principal principal, @PathVariable("id") UUID orderId) {
        orderService.cleanCart(UUID.fromString(principal.getName()), orderId);
    }

    @Operation(tags = "Корзина", summary = "Получить книги из своей корзины",
            description = "В id укажите UUID владельца корзины.")
    @GetMapping("/get-cart/{id}")
    public List<ProductSummaryResponse> getProductsCurrentCart(Principal principal, @PathVariable("id") UUID userId) {
        return orderService.getProductsCurrentCart(UUID.fromString(principal.getName()), userId);
    }

    @Operation(tags = "Корзина", summary = "Получить текущую корзину")
    @GetMapping("/cart")
    public CartResponse getCart(Principal principal) {
        return orderService.getCart(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Корзина", summary = "Добавить книгу в корзину",
            description = "Повторное добавление увеличивает количество и обновляет цену.")
    @PostMapping("/cart/items")
    public CartResponse addItem(BearerTokenAuthentication caller, @Valid @RequestBody AddCartItemRequest request) {
        return orderService.addItem(UUID.fromString(caller.getName()), caller.getToken().getTokenValue(), request);
    }

    @Operation(tags = "Корзина", summary = "Изменить количество экземпляров",
            description = "Передайте UUID позиции в itemId и новое количество в quantity.")
    @PutMapping("/cart/{orderId}/items")
    public CartResponse updateItemQuantity(Principal principal, @PathVariable UUID orderId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        return orderService.updateItemQuantity(UUID.fromString(principal.getName()), orderId, request);
    }

    @Operation(tags = "Корзина", summary = "Удалить позицию из корзины")
    @DeleteMapping("/cart/{orderId}/items/{itemId}")
    public CartResponse removeItem(Principal principal, @PathVariable UUID orderId, @PathVariable UUID itemId) {
        return orderService.removeItem(UUID.fromString(principal.getName()), orderId, itemId);
    }
}
