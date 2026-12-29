package org.magasbook.notification.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.response.NotificationResponse;
import org.magasbook.notification.service.NotificationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @Operation(tags = "Уведомления", summary = "Получить историю уведомлений",
            description = "Сначала возвращаются последние уведомления. Размер страницы от 1 до 100.")
    @GetMapping
    public PagedModel<NotificationResponse> getMyNotifications(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(notificationService.getMyNotifications(UUID.fromString(principal.getName()),
                PageRequest.of(page, size)));
    }

    @Operation(tags = "Подписки на поступление", summary = "Получить UUID книг с активной подпиской")
    @GetMapping("/subscriptions")
    public List<UUID> getSubscriptions(Principal principal) {
        return notificationService.getSubscriptions(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Подписки на поступление", summary = "Подписаться на поступление книги",
            description = "Подписка действует до следующего поступления. Повторный запрос не создаёт дубликат.")
    @PutMapping("/subscriptions/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribeToProductAvailability(Principal principal, @PathVariable UUID productId) {
        notificationService.subscribeToProductAvailability(UUID.fromString(principal.getName()), productId);
    }

    @Operation(tags = "Подписки на поступление", summary = "Отменить подписку на книгу")
    @DeleteMapping("/subscriptions/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribeFromProductAvailability(Principal principal, @PathVariable UUID productId) {
        notificationService.unsubscribeFromProductAvailability(UUID.fromString(principal.getName()), productId);
    }
}
