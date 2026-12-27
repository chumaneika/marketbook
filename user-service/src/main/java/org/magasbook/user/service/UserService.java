package org.magasbook.user.service;

import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.exception.ProfileDataAlreadyExistsException;
import org.magasbook.user.exception.ProfileNotFoundException;
import org.magasbook.user.mapper.UserMapper;
import org.magasbook.user.model.UserEntity;
import org.magasbook.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final Set<String> PROFILE_UNIQUENESS_CONSTRAINTS =
            Set.of("users_uuid_key", "users_nick_name_key", "users_email_key");

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional
    public void createProfileDraft(UUID accountId) {
        userRepository.insertDraftIfAbsent(accountId);
    }

    @Transactional
    public UserResponse createProfile(UUID accountId, CreateUserRequest request) {
        userRepository.insertDraftIfAbsent(accountId);
        UserEntity user = profileForUpdate(accountId);
        if (user.getAge() != null) {
            throw new ProfileDataAlreadyExistsException(null);
        }
        user.setFullname(userMapper.toModel(request.fullname()));
        user.setAge(request.age());
        user.setNickname(request.nickname());
        user.setEmail(request.email());
        user.setTelegramChatId(request.telegramChatId());
        if (request.preferences() != null) {
            user.getPreferences().addAll(request.preferences());
        }
        return userMapper.toResponse(save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID callerAccountId, UUID accountId) {
        requireOwner(callerAccountId, accountId);
        return userMapper.toResponse(profile(accountId));
    }

    @Transactional
    public void updateProfile(UUID callerAccountId, UpdateUserRequest request) {
        requireOwner(callerAccountId, request.getId());
        UserEntity user = profileForUpdate(request.getId());
        user.setFullname(userMapper.toModel(request.getFullname()));
        user.setNickname(request.getNickname());
        user.setAge(request.getAge());
        if (request.isEmailProvided()) {
            user.setEmail(request.getEmail());
        }
        if (request.isTelegramChatIdProvided()) {
            user.setTelegramChatId(request.getTelegramChatId());
        }
        if (request.getPreferences() != null) {
            user.getPreferences().clear();
            user.getPreferences().addAll(request.getPreferences());
        }
        save(user);
    }

    private UserEntity profile(UUID accountId) {
        return userRepository.findByUuid(accountId)
                .orElseThrow(ProfileNotFoundException::new);
    }

    private UserEntity profileForUpdate(UUID accountId) {
        return userRepository.findForUpdateByUuid(accountId)
                .orElseThrow(ProfileNotFoundException::new);
    }

    private static void requireOwner(UUID callerAccountId, UUID accountId) {
        if (!callerAccountId.equals(accountId)) {
            throw new AccessDeniedException("Only the profile owner can access it");
        }
    }

    private UserEntity save(UserEntity user) {
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && PROFILE_UNIQUENESS_CONSTRAINTS.contains(violation.getConstraintName())) {
                throw new ProfileDataAlreadyExistsException(exception);
            }
            throw exception;
        }
    }
}
