package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Permission;
import com.oshanenterprise.backend.entity.Auth.Role;
import com.oshanenterprise.backend.entity.Auth.RolePermission;
import com.oshanenterprise.backend.repository.Auth.PermissionRepository;
import com.oshanenterprise.backend.repository.Auth.RolePermissionRepository;
import com.oshanenterprise.backend.repository.Auth.RoleRepository;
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
public class RolePermissionServiceImpl implements RolePermissionService {

    private final RolePermissionRepository rolePermissionRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<RolePermission>> assignPermissionToRole(Long roleId, Long permissionId, String createdBy) {
        try {
            Role role = roleRepository.findByIdActive(roleId)
                    .orElseThrow(() -> new RuntimeException("Role not found with ID: " + roleId));
            Permission permission = permissionRepository.findByIdActive(permissionId)
                    .orElseThrow(() -> new RuntimeException("Permission not found with ID: " + permissionId));
            if (rolePermissionRepository.findActiveByRoleIdAndPermissionId(roleId, permissionId).isPresent()) {
                log.warn("Permission assignment failed: Role {} already has permission {}", roleId, permissionId);
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Role already has this permission");
            }
            RolePermission rolePermission = RolePermission.builder()
                    .role(role)
                    .permission(permission)
                    .isActive(true)
                    .isDeleted(false)
                    .createdBy(createdBy)
                    .build();
            RolePermission createdRolePermission = rolePermissionRepository.save(rolePermission);
            log.info("Permission {} assigned to role {} successfully", permissionId, roleId);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<RolePermission>builder()
                            .status("201 Created")
                            .statusDescription("Permission assigned to role successfully")
                            .data(createdRolePermission)
                            .build());
        } catch (RuntimeException e) {
            log.error("Permission assignment failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission assignment: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to assign permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> removePermissionFromRole(Long roleId, Long permissionId, String deletedBy) {
        try {
            RolePermission rolePermission = rolePermissionRepository.findActiveByRoleIdAndPermissionId(roleId, permissionId)
                    .orElseThrow(() -> new RuntimeException("Permission assignment not found for role ID: " + roleId + " and permission ID: " + permissionId));
            rolePermissionRepository.softDeleteById(rolePermission.getId(), deletedBy);
            log.info("Permission {} removed from role {} successfully", permissionId, roleId);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Permission removed from role successfully")
                    .build());
        } catch (RuntimeException e) {
            log.error("Permission removal failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission removal: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to remove permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<RolePermission>>> getPermissionsForRole(Long roleId) {
        try {
            if (!roleRepository.existsByIdActive(roleId)) {
                log.warn("Permission retrieval failed: Role not found with ID: {}", roleId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Role not found with ID: " + roleId);
            }
            List<RolePermission> rolePermissions = rolePermissionRepository.findActiveByRoleId(roleId);
            log.info("Retrieved {} permissions for role {}", rolePermissions.size(), roleId);
            return ResponseEntity.ok(ApiResponse.<List<RolePermission>>builder()
                    .status("200 OK")
                    .statusDescription("Permissions retrieved successfully")
                    .data(rolePermissions)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve permissions for role {}: {}", roleId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve permissions: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<RolePermission>>> getRolesForPermission(Long permissionId) {
        try {
            if (!permissionRepository.existsByIdActive(permissionId)) {
                log.warn("Role retrieval failed: Permission not found with ID: {}", permissionId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Permission not found with ID: " + permissionId);
            }
            List<RolePermission> rolePermissions = rolePermissionRepository.findActiveByPermissionId(permissionId);
            log.info("Retrieved {} roles for permission {}", rolePermissions.size(), permissionId);
            return ResponseEntity.ok(ApiResponse.<List<RolePermission>>builder()
                    .status("200 OK")
                    .statusDescription("Roles retrieved successfully")
                    .data(rolePermissions)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve roles for permission {}: {}", permissionId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve roles: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> removeAllPermissionsFromRole(Long roleId, String deletedBy) {
        try {
            if (!roleRepository.existsByIdActive(roleId)) {
                log.warn("Permission removal failed: Role not found with ID: {}", roleId);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Role not found with ID: " + roleId);
            }
            rolePermissionRepository.softDeleteByRoleId(roleId, deletedBy);
            log.info("All permissions removed from role {} successfully", roleId);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("All permissions removed from role successfully")
                    .build());
        } catch (Exception e) {
            log.error("Failed to remove all permissions from role {}: {}", roleId, e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to remove permissions: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<RolePermission>> restoreRolePermission(Long roleId, Long permissionId, String restoredBy) {
        try {
            RolePermission rolePermission = rolePermissionRepository.findAllDeleted()
                    .stream()
                    .filter(rp -> rp.getRole().getId().equals(roleId) && rp.getPermission().getId().equals(permissionId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Deleted permission assignment not found for role ID: " + roleId + " and permission ID: " + permissionId));
            rolePermissionRepository.restoreById(rolePermission.getId(), restoredBy);
            log.info("Permission assignment restored for role {} and permission {}", roleId, permissionId);
            return ResponseEntity.ok(ApiResponse.<RolePermission>builder()
                    .status("200 OK")
                    .statusDescription("Permission assignment restored successfully")
                    .data(rolePermission)
                    .build());
        } catch (RuntimeException e) {
            log.error("Permission assignment restoration failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission assignment restoration: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to restore permission assignment: " + e.getMessage());
        }
    }
}