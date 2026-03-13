package com.isdox.back.service;

import com.isdox.back.config.AvatarConfig;
import com.isdox.back.config.StorageConfig;
import com.isdox.back.converter.UserConverter;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.AvatarResponseDTO;
import com.isdox.back.dto.UserCreateRequestDTO;
import com.isdox.back.dto.UserResponseDTO;
import com.isdox.back.dto.UserUpdateRequestDTO;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.UnauthorizedActionException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.SystemTenantExecutionService;
import com.isdox.back.security.UserAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.isdox.back.converter.UserConverter.toUserResponseDTO;
import static com.isdox.back.security.TenantContext.clearRootTenant;
import static com.isdox.back.security.TenantContext.setRootTenant;
import static com.isdox.back.util.AppConstants.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StorageService storageService;
    private final StorageConfig storageConfig;
    private final AvatarConfig avatarConfig;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final UserAccessValidator userAccessValidator;
    private final SystemTenantExecutionService systemTenantExecutionService;

    @Transactional
    public UserResponseDTO createUser(UserCreateRequestDTO request, SecurityUser currentUser) {
        log.info("Starting user creation for email: {}", request.email());

        userAccessValidator.validateCreationAccess(request, currentUser);

        UUID targetInstitutionId = request.institutionId();
        if (targetInstitutionId == null) {
            targetInstitutionId = currentUser.getUser().getInstitutionId();
        }

        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        try {
            if (isSuperAdmin) {
                setRootTenant(true);
            }

            if (userRepository.findByEmailGlobal(request.email()).isPresent()) {
                throw new BusinessValidationException("Email already in use");
            }

            if (userRepository.findByIdentityNumberGlobal(request.identityNumber()).isPresent()) {
                throw new BusinessValidationException("Identity number already in use");
            }

            Set<Department> departments = null;
            if (request.departmentIds() != null && !request.departmentIds().isEmpty()) {
                Collection<Department> fetchedDepartments = isSuperAdmin ?
                        departmentRepository.findAllByIdGlobal(request.departmentIds()) : 
                        departmentRepository.findAllById(request.departmentIds());
                        
                departments = new HashSet<>(fetchedDepartments);
                if (departments.size() != request.departmentIds().size()) {
                    throw new BusinessValidationException("One or more departments not found");
                }
                
                final UUID finalTargetInstitutionId = targetInstitutionId;
                boolean allMatch = departments.stream().allMatch(d -> d.getInstitutionId().equals(finalTargetInstitutionId));
                if (!allMatch) {
                    throw new BusinessValidationException("Cannot assign departments from a different institution");
                }
            }

            User user = User.builder()
                    .email(request.email())
                    .passwordHash(passwordEncoder.encode(request.password()))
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

            log.info("User {} created successfully by {}", user.getId(), currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.CREATE, "User", user.getId().toString(), "Created user", null);

            return toUserResponseDTO(user);
        } finally {
            if (isSuperAdmin) {
                clearRootTenant();
            }
        }
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(UUID id, SecurityUser currentUser) {
        log.info("Fetching user details for ID: {}", id);
        
        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(id, isSuperAdmin);

        userAccessValidator.validateReadAccess(user, currentUser);

        return toUserResponseDTO(user);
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
            if (userRepository.findByEmailGlobal(request.email()).isPresent()) {
                throw new BusinessValidationException("Email already in use");
            }
            user.setEmail(request.email());
        }

        if (request.firstName() != null) user.setFirstName(request.firstName());
        if (request.lastName() != null) user.setLastName(request.lastName());

        if (request.identityType() != null) user.setIdentityType(request.identityType());
        
        if (request.identityNumber() != null && !request.identityNumber().equals(user.getIdentityNumber())) {
            if (userRepository.findByIdentityNumberGlobal(request.identityNumber()).isPresent()) {
                throw new BusinessValidationException("Identity number already in use");
            }
            user.setIdentityNumber(request.identityNumber());
        }

        if (request.roles() != null) {
            user.setRoles(new HashSet<>(request.roles()));
        }

        try {
            if (isSuperAdmin) {
                setRootTenant(true);
            }
            
            if (request.departmentIds() != null) {
                if (request.departmentIds().isEmpty()) {
                    user.setDepartments(new HashSet<>());
                } else {
                    Collection<Department> departments = isSuperAdmin ?
                            departmentRepository.findAllByIdGlobal(request.departmentIds()) :
                            departmentRepository.findAllById(request.departmentIds());
                            
                    if (departments.size() != request.departmentIds().size()) {
                        throw new BusinessValidationException("One or more departments not found");
                    }
                    User finalUser = user;
                    boolean allMatch = departments.stream().allMatch(d -> d.getInstitutionId().equals(finalUser.getInstitutionId()));
                    if (!allMatch) {
                        throw new BusinessValidationException("Cannot assign departments from a different institution");
                    }
                    user.setDepartments(new HashSet<>(departments));
                }
            }
            
            user = userRepository.saveAndFlush(user);
    
            log.info("User {} successfully updated by {}", id, currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.UPDATE, "User", user.getId().toString(), "Updated user details", null);
    
            return toUserResponseDTO(user);
        } finally {
            if (isSuperAdmin) {
                clearRootTenant();
            }
        }
    }

    @Transactional
    public void deleteUser(UUID id, SecurityUser currentUser) {
        log.info("Soft deleting and anonymizing user: {}", id);
        
        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(id, isSuperAdmin);
        
        userAccessValidator.validateDeleteAccess(user, currentUser);

        user.setActive(false);
        user.setAnonymizedAt(LocalDateTime.now());
        
        user.setEmail(id.toString() + DELETED_USER_EMAIL_DOMAIN);
        user.setFirstName(ANONYMIZED_PREFIX + id.toString().substring(0, 8));
        user.setLastName(DELETED_VALUE);
        user.setIdentityNumber(ANONYMIZED_PREFIX + UUID.randomUUID().toString().substring(0, 8));
        user.setPasswordHash("DELETED_" + UUID.randomUUID());
        user.setProfileImageUrl(null);
        user.setDepartments(new HashSet<>());
        user.setRoles(new HashSet<>());

        try {
            if (isSuperAdmin) {
                setRootTenant(true);
            }
            userRepository.saveAndFlush(user);
    
            log.info("User {} soft deleted and anonymized by {}", id, currentUser.getUser().getId());
            auditLogService.logAction(currentUser.getUser().getInstitutionId(), currentUser.getUser().getId(), currentUser.getUsername(), AuditAction.DELETE, "User", user.getId().toString(), "Soft deleted and anonymized user", null);
        } finally {
            if (isSuperAdmin) {
                clearRootTenant();
            }
        }
    }

    @Transactional
    public AvatarResponseDTO uploadAvatar(UUID userId, MultipartFile file, SecurityUser currentUser) {
        log.info("Starting avatar upload for user: {}", userId);

        validateImage(file);
        
        boolean isSuperAdmin = currentUser.getUser().getRoles().contains(UserRole.SUPER_ADMIN);

        User user = findUserById(userId, isSuperAdmin);
        
        userAccessValidator.validateUpdateAccess(user, null, currentUser);

        try {
            byte[] processedImage = processImage(file);
            String filename = userId + FILE_EXTENSION_JPG;

            storageService.uploadPublicAvatar(filename, processedImage, IMAGE_JPEG_VALUE);

            String avatarUrl = storageConfig.getAvatarPublicUrl() + URL_SEPARATOR + filename;
            user.setProfileImageUrl(avatarUrl);
            
            try {
                if (isSuperAdmin) {
                    setRootTenant(true);
                }
                userRepository.saveAndFlush(user);
            } finally {
                if (isSuperAdmin) {
                    clearRootTenant();
                }
            }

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

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Image file cannot be empty");
        }

        if (file.getContentType() == null || !avatarConfig.getAllowedContentTypes().contains(file.getContentType())) {
            throw new BusinessValidationException("Invalid file type.");
        }

        if (file.getSize() > avatarConfig.getMaxFileSize()) {
            throw new BusinessValidationException("File size exceeds maximum limit");
        }
    }

    private byte[] processImage(MultipartFile file) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        Thumbnails.of(file.getInputStream())
                .size(256, 256)
                .outputFormat("jpg")
                .outputQuality(0.8)
                .toOutputStream(outputStream);

        return outputStream.toByteArray();
    }
}
