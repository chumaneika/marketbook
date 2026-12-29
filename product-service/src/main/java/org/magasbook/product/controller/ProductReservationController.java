package org.magasbook.product.controller;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.ReserveProductRequest;
import org.magasbook.product.service.ProductReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products/reservations")
@PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
@RequiredArgsConstructor
public class ProductReservationController {
    private final ProductReservationService productReservationService;

    @Operation(tags = "Резервы", summary = "Зарезервировать книги для заказа",
            description = "Только ADMIN и SENIOR_ADMIN. Передайте массив позиций с productId, quantity и unitPrice."
                    + " Резерв сразу уменьшает остаток. Повтор с тем же составом безопасен.")
    @PutMapping("/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserveProducts(@PathVariable UUID orderId,
            @RequestBody @NotEmpty List<@NotNull @Valid ReserveProductRequest> items) {
        productReservationService.reserveProducts(orderId, items);
    }

    @Operation(tags = "Резервы", summary = "Подтвердить резерв при выдаче",
            description = "Только ADMIN и SENIOR_ADMIN. Повторного списания книг не происходит.")
    @PutMapping("/{orderId}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmReservation(@PathVariable UUID orderId) {
        productReservationService.confirmReservation(orderId);
    }

    @Operation(tags = "Резервы", summary = "Освободить резерв",
            description = "Только ADMIN и SENIOR_ADMIN. Возвращает книги в продажу. Подтверждённый резерв освободить"
                    + " нельзя.")
    @PutMapping("/{orderId}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void releaseReservation(@PathVariable UUID orderId) {
        productReservationService.releaseReservation(orderId);
    }
}
