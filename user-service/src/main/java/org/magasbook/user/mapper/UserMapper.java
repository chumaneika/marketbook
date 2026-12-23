package org.magasbook.user.mapper;

import org.magasbook.user.dto.request.FullnameRequest;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.model.Fullname;
import org.magasbook.user.model.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    Fullname toModel(FullnameRequest request);

    @Mapping(target = "id", source = "uuid")
    @Mapping(target = "markerIds", source = "markedProductUuids")
    UserResponse toResponse(UserEntity user);
}
