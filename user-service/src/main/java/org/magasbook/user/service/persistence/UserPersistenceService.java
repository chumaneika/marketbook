package org.magasbook.user.service.persistence;

import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.user.exception.ProfileDataAlreadyExistsException;
import org.magasbook.user.exception.ProfileNotFoundException;
import org.magasbook.user.model.UserEntity;
import org.magasbook.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class UserPersistenceService {
    private static final Set<String> PROFILE_UNIQUENESS_CONSTRAINTS =
            Set.of("users_uuid_key", "users_nick_name_key", "users_email_key");

    private final UserRepository userRepository;

    public void createDraftIfAbsent(UUID accountId) {
        userRepository.insertDraftIfAbsent(accountId);
    }

    public UserEntity getOrCreateDraftForUpdate(UUID accountId) {
        createDraftIfAbsent(accountId);
        return getProfileForUpdate(accountId);
    }

    public UserEntity getProfile(UUID accountId) {
        return userRepository.findByUuid(accountId)
                .orElseThrow(ProfileNotFoundException::new);
    }

    public UserEntity getProfileForUpdate(UUID accountId) {
        return userRepository.findForUpdateByUuid(accountId)
                .orElseThrow(ProfileNotFoundException::new);
    }

    public void deleteProfile(UUID accountId) {
        userRepository.delete(getProfileForUpdate(accountId));
    }

    public UserEntity save(UserEntity user) {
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
