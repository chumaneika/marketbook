package org.magasbook.user.mapper;

import java.util.UUID;

import org.magasbook.user.dto.request.AddAddressRequest;
import org.magasbook.user.dto.request.FullnameRequest;
import org.magasbook.user.dto.response.AddressResponse;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.model.DeliveryAddress;
import org.magasbook.user.model.Fullname;
import org.magasbook.user.model.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    Fullname toModel(FullnameRequest request);

    DeliveryAddress toAddress(UUID id, AddAddressRequest request);

    AddressResponse toAddressResponse(DeliveryAddress address);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "markerIds", source = "markedProductUuids")
    UserResponse toResponse(UserEntity user);
}
