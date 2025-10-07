package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Role;
import com.oshanenterprise.backend.entity.Auth.User;
import com.oshanenterprise.backend.entity.Auth.UserRole;
import com.oshanenterprise.backend.repository.Auth.RoleRepository;
import com.oshanenterprise.backend.repository.Auth.UserRepository;
import com.oshanenterprise.backend.repository.Auth.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserRoleServiceImpl implements UserRoleService{

    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<UserRole>> assignRoleToUser(Long userId, Long roleId, String createdBy) {
        try {
            User user = userRepository.findByIdActive(userId)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
            Role role = roleRepository.findByIdActive(roleId)
                    .orElseThrow(() -> new RuntimeException("Role not found with ID: " + roleId));
            if (userRoleRepository.findActiveByUserIdAndRoleId(userId, roleId).isPresent()) {
                log.warn("Role assignment failed: User {} already has role {}", userId, roleId);
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "User already has this role");
            }
            UserRole userRole = UserRole.builder()
                    .user(user)
                    .role(role)
                    .isActive(true)
                    .isDeleted(false)
                    .createdBy(createdBy)
                    .build();
            UserRole createdUserRole = userRoleRepository.save(userRole);
            log.info("Role {} assigned to user {} successfully", roleId, userId);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<UserRole>builder()
                            .status("201 Created")
                            .statusDescription("Role assigned to user successfully")
                            .data(createdUserRole)
                            .build());
        } catch (RuntimeException e) {
            log.error("Role assignment failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role assignment: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to assign role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> removeRoleFromUser(Long userId, Long roleId, String deletedBy) {
        try {
            UserRole userRole = userRoleRepository.findActiveByUserIdAndRoleId(userId, roleId)
                    .orElseThrow(() -> new RuntimeException("Role assignment not found for user ID: " + userId + " and role ID: " + roleId));
            userRoleRepository.softDeleteById(userRole.getId(), deletedBy);
            log.info("Role {} removed from user {} successfully", roleId, userId);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Role removed from user successfully")
                    .build());
        } catch (RuntimeException e) {
            log.error("Role removal failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role removal: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to remove role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<UserRole>>> getRolesForUser(Long userId) {
        try {
            if (!userRepository.existsByIdActive(userId)) {
                log.warn("User role retrieval failed: User not found with ID: {}", userId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "User not found with ID: " + userId);
            }
            List<UserRole> userRoles = userRoleRepository.findActiveByUserId(userId);
            log.info("Retrieved {} roles for user {}", userRoles.size(), userId);
            return ResponseEntity.ok(ApiResponse.<List<UserRole>>builder()
                    .status("200 OK")
                    .statusDescription("Roles retrieved successfully")
                    .data(userRoles)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve roles for user {}: {}", userId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve roles: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<UserRole>>> getUsersForRole(Long roleId) {
        try {
            if (!roleRepository.existsByIdActive(roleId)) {
                log.warn("User retrieval failed: Role not found with ID: {}", roleId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Role not found with ID: " + roleId);
            }
            List<UserRole> userRoles = userRoleRepository.findActiveByRoleId(roleId);
            log.info("Retrieved {} users for role {}", userRoles.size(), roleId);
            return ResponseEntity.ok(ApiResponse.<List<UserRole>>builder()
                    .status("200 OK")
                    .statusDescription("Users retrieved successfully")
                    .data(userRoles)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve users for role {}: {}", roleId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve users: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> removeAllRolesFromUser(Long userId, String deletedBy) {
        try {
            if (!userRepository.existsByIdActive(userId)) {
                log.warn("Role removal failed: User not found with ID: {}", userId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "User not found with ID: " + userId);
            }
            userRoleRepository.softDeleteByUserId(userId, deletedBy);
            log.info("All roles removed from user {} successfully", userId);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("All roles removed from user successfully")
                    .build());
        } catch (Exception e) {
            log.error("Failed to remove all roles from user {}: {}", userId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to remove roles: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<UserRole>> restoreUserRole(Long userId, Long roleId, String restoredBy) {
        try {
            UserRole userRole = userRoleRepository.findAllDeleted()
                    .stream()
                    .filter(ur -> ur.getUser().getId().equals(userId) && ur.getRole().getId().equals(roleId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Deleted role assignment not found for user ID: " + userId + " and role ID: " + roleId));
            userRoleRepository.restoreById(userRole.getId(), restoredBy);
            log.info("Role assignment restored for user {} and role {}", userId, roleId);
            return ResponseEntity.ok(ApiResponse.<UserRole>builder()
                    .status("200 OK")
                    .statusDescription("Role assignment restored successfully")
                    .data(userRole)
                    .build());
        } catch (RuntimeException e) {
            log.error("Role assignment restoration failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role assignment restoration: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to restore role assignment: " + e.getMessage());
        }
    }
}