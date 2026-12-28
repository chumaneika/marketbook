package org.magasbook.user.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.exception.ProfileDataAlreadyExistsException;
import org.magasbook.user.mapper.UserMapper;
import org.magasbook.user.model.UserEntity;
import org.magasbook.user.service.persistence.UserPersistenceService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserPersistenceService userPersistenceService;
    private final UserMapper userMapper;

    @Transactional
    public void createProfileDraft(UUID accountId) {
        userPersistenceService.createDraftIfAbsent(accountId);
    }

    @Transactional
    public UserResponse createProfile(UUID accountId, CreateUserRequest request) {
        UserEntity user = userPersistenceService.getOrCreateDraftForUpdate(accountId);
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
        return userMapper.toResponse(userPersistenceService.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID callerAccountId, UUID accountId) {
        requireOwner(callerAccountId, accountId);
        return userMapper.toResponse(userPersistenceService.getProfile(accountId));
    }

    @Transactional
    public void updateProfile(UUID callerAccountId, UpdateUserRequest request) {
        requireOwner(callerAccountId, request.getId());
        UserEntity user = userPersistenceService.getProfileForUpdate(request.getId());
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
        userPersistenceService.save(user);
    }

    private static void requireOwner(UUID callerAccountId, UUID accountId) {
        if (!callerAccountId.equals(accountId)) {
            throw new AccessDeniedException("Only the profile owner can access it");
        }
    }
}
