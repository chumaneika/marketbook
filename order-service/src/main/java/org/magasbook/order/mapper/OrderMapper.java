package org.magasbook.order.mapper;

import org.magasbook.order.dto.response.CartItemResponse;
import org.magasbook.order.dto.response.CartResponse;
import org.magasbook.order.dto.response.OrderResponse;
import org.magasbook.order.dto.response.OrderSummaryResponse;
import org.magasbook.order.dto.response.ProductSummaryResponse;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.OrderItemEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {
    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "items", source = "orderItems")
    CartResponse toCart(OrderEntity order);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "userId", source = "userUuid")
    @Mapping(target = "items", source = "orderItems")
    OrderResponse toOrder(OrderEntity order);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "userId", source = "userUuid")
    OrderSummaryResponse toOrderSummary(OrderEntity order);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "productId", source = "productUuid")
    @Mapping(target = "title", source = "productTitle")
    @Mapping(target = "price", source = "unitPrice")
    CartItemResponse toItem(OrderItemEntity item);

    @Mapping(target = "id", source = "productUuid")
    @Mapping(target = "title", source = "productTitle")
    @Mapping(target = "price", source = "unitPrice")
    @Mapping(target = "author", source = "productAuthor")
    @Mapping(target = "photo", source = "productPhoto")
    @Mapping(target = "weight", source = "productWeight")
    ProductSummaryResponse toProductSummary(OrderItemEntity item);
}
