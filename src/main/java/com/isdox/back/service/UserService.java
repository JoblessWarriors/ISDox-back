package com.isdox.back.service;

import com.isdox.back.config.StorageConfig;
import com.isdox.back.converter.UserConverter;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.user.AvatarResponseDTO;
import com.isdox.back.dto.user.UserChangePasswordRequestDTO;
import com.isdox.back.dto.user.UserCreateRequestDTO;
import com.isdox.back.dto.user.UserResponseDTO;
import com.isdox.back.dto.user.UserUpdateRequestDTO;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.UnauthorizedActionException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.tenant.SystemTenantExecutionService;
import com.isdox.back.security.UserAccessValidator;
import com.isdox.back.service.validator.UserValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import com.isdox.back.event.UserCreatedEvent;

import static com.isdox.back.converter.UserConverter.toUserResponseDTO;
import static com.isdox.back.security.tenant.TenantContext.*;
import static com.isdox.back.util.AppConstants.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final StorageService storageService;
    private final StorageConfig storageConfig;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final UserAccessValidator userAccessValidator;
    private final SystemTenantExecutionService systemTenantExecutionService;
    private final UserValidator userValidator;
    private final ImageProcessingService imageProcessingService;
    private final PasswordGeneratorService passwordGeneratorService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public UserResponseDTO createUser(UserCreateRequestDTO request, SecurityUser currentUser) {
        log.info("Starting user creation for email: {}", request.email());

        userAccessValidator.validateCreationAccess(request, currentUser);

        UUID resolvedInstitutionId = request.institutionId();
        if (resolvedInstitutionId == null) {
            resolvedInstitutionId = currentUser.getUser().getInstitutionId();
        }
        final UUID targetInstitutionId = resolvedInstitutionId;

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        return executeWithTenantContext(isSuperAdmin, () -> {
            userValidator.validateEmailUniqueness(request.email());
            userValidator.validateIdentityNumberUniqueness(request.identityNumber());

            Set<Department> departments = userValidator.validateAndFetchDepartments(
                    request.departmentIds(), targetInstitutionId, isSuperAdmin);

            String generatedPassword = passwordGeneratorService.generate();

            User user = User.builder()
                    .email(request.email())
                    .passwordHash(passwordEncoder.encode(generatedPassword))
                    .firstName(request.firstName())
                    .lastName(request.lastName())
                    .identityType(request.identityType())
                    .identityNumber(request.identityNumber())
                    .roles(request.roles())
                    .departments(departments)
                    .isActive(true)
                    .institutionId(targetInstitutionId)
                    .build();

            user = userRepository.saveAndFlush(user);

            eventPublisher.publishEvent(new UserCreatedEvent(user.getEmail(), generatedPassword));

            log.info("User {} created successfully by {}", user.getId(), currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.CREATE, "User", user.getId().toString(), "Created user", null);

            return toUserResponseDTO(user);
        });
    }

    @Transactional
    public void changePassword(UUID id, UserChangePasswordRequestDTO request, SecurityUser currentUser) {
        log.info("Starting password change for user: {}", id);

        if (!currentUser.getUser().getId().equals(id)) {
            throw new UnauthorizedActionException("You can only change your own password.");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

        userValidator.validatePasswordChange(request.oldPassword(), request.newPassword(), request.confirmedPassword(), user.getPasswordHash());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));

        userRepository.saveAndFlush(user);
        
        log.info("Password successfully changed for user: {}", id);
        auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.UPDATE, "User", user.getId().toString(), "Changed password", null);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(UUID id, SecurityUser currentUser) {
        log.info("Fetching user details for ID: {}", id);

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        return executeWithTenantContext(isSuperAdmin, () -> {
            User user = findUserById(id, isSuperAdmin);
            userAccessValidator.validateReadAccess(user, currentUser);
            return toUserResponseDTO(user);
        });
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> getAllUsers(Specification<User> spec, Pageable pageable, SecurityUser currentUser) {
        log.info("Fetching paginated list of users");

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentUser.getUser().getRoles().contains(UserRole.INSTITUTION_ADMIN);

        if (!isSuperAdmin && !isInstitutionAdmin) {
            throw new UnauthorizedActionException("You are not authorized to view the user list");
        }

        try {
            if (isSuperAdmin) {
                setRootTenant(true);
                return systemTenantExecutionService.executeAsRootReadOnly(() ->
                        userRepository.findAll(spec, pageable).map(UserConverter::toUserResponseDTO)
                );
            } else {
                return userRepository.findAll(spec, pageable).map(UserConverter::toUserResponseDTO);
            }
        } finally {
            if (isSuperAdmin) {
                clearRootTenant();
            }
        }
    }

    @Transactional
    public UserResponseDTO updateUser(UUID id, UserUpdateRequestDTO request, SecurityUser currentUser) {
        log.info("Updating user: {}", id);

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(id, isSuperAdmin);

        userAccessValidator.validateUpdateAccess(user, request, currentUser);

        if (request.email() != null && !request.email().equals(user.getEmail())) {
            userValidator.validateEmailUniqueness(request.email());
            user.setEmail(request.email());
        }

        if (request.firstName() != null) user.setFirstName(request.firstName());
        if (request.lastName() != null) user.setLastName(request.lastName());
        if (request.identityType() != null) user.setIdentityType(request.identityType());

        if (request.identityNumber() != null && !request.identityNumber().equals(user.getIdentityNumber())) {
            userValidator.validateIdentityNumberUniqueness(request.identityNumber());
            user.setIdentityNumber(request.identityNumber());
        }

        if (request.roles() != null) {
            user.setRoles(new HashSet<>(request.roles()));
        }

        return executeWithTenantContext(isSuperAdmin, () -> {
            if (request.departmentIds() != null) {
                Set<Department> departments = userValidator.validateAndFetchDepartments(
                        request.departmentIds(), user.getInstitutionId(), isSuperAdmin);
                user.setDepartments(departments);
            }

            User savedUser = userRepository.saveAndFlush(user);

            log.info("User {} successfully updated by {}", id, currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.UPDATE, "User", savedUser.getId().toString(), "Updated user details", null);

            return toUserResponseDTO(savedUser);
        });
    }

    @Transactional
    public void deleteUser(UUID id, SecurityUser currentUser) {
        log.info("Soft deleting and anonymizing user: {}", id);

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(id, isSuperAdmin);

        userAccessValidator.validateDeleteAccess(user, currentUser);

        user.anonymize(DELETED_USER_EMAIL_DOMAIN, ANONYMIZED_PREFIX, DELETED_VALUE);

        executeWithTenantContext(isSuperAdmin, () -> {
            userRepository.saveAndFlush(user);

            log.info("User {} soft deleted and anonymized by {}", id, currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.DELETE, "User", user.getId().toString(), "Soft deleted and anonymized user", null);
            return null;
        });
    }

    @Transactional
    public AvatarResponseDTO uploadAvatar(UUID userId, MultipartFile file, SecurityUser currentUser) {
        log.info("Starting avatar upload for user: {}", userId);

        imageProcessingService.validateImage(file);

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(userId, isSuperAdmin);

        userAccessValidator.validateAvatarUploadAccess(user, currentUser);

        try {
            byte[] processedImage = imageProcessingService.processImageAsThumbnail(file);
            String filename = userId + FILE_EXTENSION_JPG;

            storageService.uploadPublicAvatar(filename, processedImage, IMAGE_JPEG_VALUE);

            String avatarUrl = storageConfig.getAvatarPublicUrl() + URL_SEPARATOR + filename;
            user.setProfileImageUrl(avatarUrl);

            executeWithTenantContext(isSuperAdmin, () -> {
                userRepository.saveAndFlush(user);
                return null;
            });

            log.info("Successfully updated avatar for user: {}", userId);

            return new AvatarResponseDTO(avatarUrl);

        } catch (IOException e) {
            log.error("Failed to process image for user: {}", userId, e);
            throw new BusinessValidationException("Failed to process image file");
        }
    }

    private User findUserById(UUID id, boolean isSuperAdmin) {
        if (isSuperAdmin) {
            return userRepository.findByIdGlobal(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
        } else {
            return userRepository.findById(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
        }
    }

    private <T> T executeWithTenantContext(boolean isSuperAdmin, Supplier<T> action) {
        if (isSuperAdmin) {
            boolean wasRoot = isRootTenant();
            try {
                setRootTenant(true);
                return action.get();
            } finally {
                if (!wasRoot) {
                    clearRootTenant();
                }
            }
        } else {
            return action.get();
        }
    }
}
