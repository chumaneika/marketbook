package org.magasbook.user.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.user.dto.request.AddAddressRequest;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdatePreferencesRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.AddressResponse;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.exception.ProfileDataAlreadyExistsException;
import org.magasbook.user.mapper.UserMapper;
import org.magasbook.user.model.DeliveryAddress;
import org.magasbook.user.model.Preferences;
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
        replacePreferences(user, request.preferences());
        return userMapper.toResponse(userPersistenceService.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID callerAccountId, UUID accountId) {
        requireOwner(callerAccountId, accountId);
        return getCurrentUser(accountId);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID accountId) {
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
        replacePreferences(user, request.getPreferences());
        userPersistenceService.save(user);
    }

    @Transactional
    public void deleteProfile(UUID accountId) {
        userPersistenceService.deleteProfile(accountId);
    }

    @Transactional
    public void updatePreferences(UUID accountId, UpdatePreferencesRequest request) {
        replacePreferences(userPersistenceService.getProfileForUpdate(accountId), request.preferences());
    }

    @Transactional(readOnly = true)
    public Set<UUID> getFavorites(UUID accountId) {
        return Set.copyOf(userPersistenceService.getProfile(accountId).getMarkedProductUuids());
    }

    @Transactional
    public void addToFavorites(UUID accountId, UUID productId) {
        userPersistenceService.getProfileForUpdate(accountId).getMarkedProductUuids().add(productId);
    }

    @Transactional
    public void removeFromFavorites(UUID accountId, UUID productId) {
        userPersistenceService.getProfileForUpdate(accountId).getMarkedProductUuids().remove(productId);
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getAddresses(UUID accountId) {
        return userPersistenceService.getProfile(accountId).getAddresses().stream()
                .map(userMapper::toAddressResponse).toList();
    }

    @Transactional
    public AddressResponse addAddress(UUID accountId, AddAddressRequest request) {
        UserEntity user = userPersistenceService.getProfileForUpdate(accountId);
        DeliveryAddress address = userMapper.toAddress(UUID.randomUUID(), request);
        user.getAddresses().add(address);
        return userMapper.toAddressResponse(address);
    }

    @Transactional
    public void removeAddress(UUID accountId, UUID addressId) {
        userPersistenceService.getProfileForUpdate(accountId).getAddresses()
                .removeIf(address -> address.id().equals(addressId));
    }

    private static void replacePreferences(UserEntity user, List<Preferences> preferences) {
        if (preferences != null) {
            user.getPreferences().clear();
            user.getPreferences().addAll(new LinkedHashSet<>(preferences));
        }
    }

    private static void requireOwner(UUID callerAccountId, UUID accountId) {
        if (!callerAccountId.equals(accountId)) {
            throw new AccessDeniedException("Only the profile owner can access it");
        }
    }
}
