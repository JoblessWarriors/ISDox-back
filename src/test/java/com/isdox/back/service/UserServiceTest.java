package com.isdox.back.service;

import com.isdox.back.config.StorageConfig;
import com.isdox.back.domain.User;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.tenant.SystemTenantExecutionService;
import com.isdox.back.security.UserAccessValidator;
import com.isdox.back.service.validator.UserValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private StorageConfig storageConfig;

    @Mock
    private ImageProcessingService imageProcessingService;

    @Mock
    private UserValidator userValidator;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private UserAccessValidator userAccessValidator;

    @Mock
    private SystemTenantExecutionService systemTenantExecutionService;

    @InjectMocks
    private UserService userService;

    private UUID userId;
    private SecurityUser currentUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        User testUser = new User();
        testUser.setId(userId);
        testUser.setEmail("test@example.com");
        testUser.setPasswordHash("hash");
        testUser.setRoles(Collections.emptySet());
        currentUser = new SecurityUser(testUser, Collections.emptyList());
    }

    @Test
    void uploadAvatar_shouldThrowException_whenUserNotFound() {
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", "test data".getBytes());

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.uploadAvatar(userId, file, currentUser))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("User not found with id: " + userId);
    }

    @Test
    void uploadAvatar_shouldThrowException_whenFileIsEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", new byte[0]);
        doThrow(new BusinessValidationException("Image file cannot be empty")).when(imageProcessingService).validateImage(file);

        assertThatThrownBy(() -> userService.uploadAvatar(userId, file, currentUser))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Image file cannot be empty");
    }

    @Test
    void uploadAvatar_shouldThrowException_whenFileTypeIsInvalid() {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "test data".getBytes());
        doThrow(new BusinessValidationException("Invalid file type.")).when(imageProcessingService).validateImage(file);

        assertThatThrownBy(() -> userService.uploadAvatar(userId, file, currentUser))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Invalid file type.");
    }

    @Test
    void uploadAvatar_shouldThrowException_whenFileIsTooLarge() {
        byte[] largeData = new byte[6 * 1024 * 1024]; // 6MB
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", largeData);
        doThrow(new BusinessValidationException("File size exceeds maximum limit")).when(imageProcessingService).validateImage(file);

        assertThatThrownBy(() -> userService.uploadAvatar(userId, file, currentUser))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("File size exceeds maximum limit");
    }
}

