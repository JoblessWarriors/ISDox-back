package com.isdox.back.security;

import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.user.UserCreateRequestDTO;
import com.isdox.back.dto.user.UserUpdateRequestDTO;
import com.isdox.back.exception.UnauthorizedActionException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class UserAccessValidator {

    public void validateCreationAccess(UserCreateRequestDTO request, SecurityUser currentUser) {
        Set<UserRole> currentRoles = currentUser.getUser().getRoles();
        boolean isSuperAdmin = currentRoles.contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentRoles.contains(UserRole.INSTITUTION_ADMIN);

        if (!isSuperAdmin && !isInstitutionAdmin) {
            throw new UnauthorizedActionException("You are not authorized to create users");
        }

        if (isInstitutionAdmin && !isSuperAdmin) {
            if (request.roles() != null && request.roles().contains(UserRole.SUPER_ADMIN)) {
                throw new UnauthorizedActionException("Institution Admins cannot create Super Admins");
            }
            if (request.institutionId() != null && !request.institutionId().equals(currentUser.getUser().getInstitutionId())) {
                throw new UnauthorizedActionException("Institution Admins cannot create users for other institutions");
            }
        }
    }

    public void validateReadAccess(User targetUser, SecurityUser currentUser) {
        if (currentUser.getUser().getId().equals(targetUser.getId())) {
            return;
        }

        Set<UserRole> currentRoles = currentUser.getUser().getRoles();
        boolean isSuperAdmin = currentRoles.contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentRoles.contains(UserRole.INSTITUTION_ADMIN);

        if (isSuperAdmin) {
            return;
        }

        if (isInstitutionAdmin) {
            if (!targetUser.getInstitutionId().equals(currentUser.getUser().getInstitutionId())) {
                throw new UnauthorizedActionException("You cannot access users outside your institution");
            }
            return;
        }

        throw new UnauthorizedActionException("You are not authorized to view this user");
    }

    public void validateUpdateAccess(User targetUser, UserUpdateRequestDTO request, SecurityUser currentUser) {
        Set<UserRole> currentRoles = currentUser.getUser().getRoles();
        boolean isSuperAdmin = currentRoles.contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentRoles.contains(UserRole.INSTITUTION_ADMIN);

        if (!isSuperAdmin && !isInstitutionAdmin) {
            throw new UnauthorizedActionException("You are not authorized to update users. Only administrators can perform this action.");
        }

        if (isSuperAdmin) {
            return;
        }

        if (!targetUser.getInstitutionId().equals(currentUser.getUser().getInstitutionId())) {
            throw new UnauthorizedActionException("You cannot modify users outside your institution");
        }
        if (targetUser.getRoles().contains(UserRole.SUPER_ADMIN)) {
            throw new UnauthorizedActionException("You cannot modify Super Admins");
        }
        if (request != null && request.roles() != null && request.roles().contains(UserRole.SUPER_ADMIN)) {
            throw new UnauthorizedActionException("You cannot grant Super Admin role");
        }
    }

    public void validateAvatarUploadAccess(User targetUser, SecurityUser currentUser) {
        if (currentUser.getUser().getId().equals(targetUser.getId())) {
            return;
        }

        Set<UserRole> currentRoles = currentUser.getUser().getRoles();
        boolean isSuperAdmin = currentRoles.contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentRoles.contains(UserRole.INSTITUTION_ADMIN);

        if (!isSuperAdmin && !isInstitutionAdmin) {
            throw new UnauthorizedActionException("You are not authorized to update avatars for other users. Only administrators can perform this action.");
        }

        if (isSuperAdmin) {
            return;
        }

        if (!targetUser.getInstitutionId().equals(currentUser.getUser().getInstitutionId())) {
            throw new UnauthorizedActionException("You cannot modify users outside your institution");
        }
    }

    public void validateDeleteAccess(User targetUser, SecurityUser currentUser) {
        Set<UserRole> currentRoles = currentUser.getUser().getRoles();
        boolean isSuperAdmin = currentRoles.contains(UserRole.SUPER_ADMIN);
        boolean isInstitutionAdmin = currentRoles.contains(UserRole.INSTITUTION_ADMIN);

        if (isSuperAdmin) {
            return;
        }

        if (isInstitutionAdmin) {
            if (!targetUser.getInstitutionId().equals(currentUser.getUser().getInstitutionId())) {
                throw new UnauthorizedActionException("You cannot delete users outside your institution");
            }
            if (targetUser.getRoles().contains(UserRole.SUPER_ADMIN)) {
                throw new UnauthorizedActionException("You cannot delete Super Admins");
            }
            return;
        }

        throw new UnauthorizedActionException("You are not authorized to delete users");
    }
}
