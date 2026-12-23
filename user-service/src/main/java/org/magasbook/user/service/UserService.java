package org.magasbook.user.service;

import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.mapper.UserMapper;
import org.magasbook.user.model.UserEntity;
import org.magasbook.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final Set<String> PROFILE_UNIQUENESS_CONSTRAINTS =
            Set.of("users_uuid_key", "users_nick_name_key", "users_email_key");

    private final UserRepository users;
    private final UserMapper mapper;

    @Transactional
    public UserResponse createProfile(UUID accountId, CreateUserRequest request) {
        var user = new UserEntity(accountId, mapper.toModel(request.fullname()), request.age());
        user.setNickname(request.nickname());
        user.setEmail(request.email());
        if (request.preferences() != null) {
            user.getPreferences().addAll(request.preferences());
        }
        return mapper.toResponse(save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID caller, UUID id) {
        requireOwner(caller, id);
        return mapper.toResponse(profile(id));
    }

    @Transactional
    public void updateProfile(UUID caller, UpdateUserRequest request) {
        requireOwner(caller, request.id());
        UserEntity user = profile(request.id());
        user.setFullname(mapper.toModel(request.fullname()));
        user.setNickname(request.nickname());
        user.setAge(request.age());
        user.setEmail(request.email());
        if (request.preferences() != null) {
            user.getPreferences().clear();
            user.getPreferences().addAll(request.preferences());
        }
        save(user);
    }

    private UserEntity profile(UUID id) {
        return users.findByUuid(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    private static void requireOwner(UUID caller, UUID id) {
        if (!caller.equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the profile owner can access it");
        }
    }

    private UserEntity save(UserEntity user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && PROFILE_UNIQUENESS_CONSTRAINTS.contains(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile, nickname or email already exists");
            }
            throw exception;
        }
    }
}
