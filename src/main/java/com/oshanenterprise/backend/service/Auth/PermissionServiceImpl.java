package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Permission;
import com.oshanenterprise.backend.repository.Auth.PermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.oshanenterprise.backend.utils.KeyBok.SUCCESS;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionServiceImpl implements PermissionService{

    private final PermissionRepository permissionRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Permission>> createPermission(Permission permission) {
        try {
            if (permissionRepository.findActiveByName(permission.getName()).isPresent()) {
                log.warn("Permission creation failed: Permission {} already exists", permission.getName());
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Permission already exists: " + permission.getName());
            }
            if (permission.getName() == null || permission.getName().trim().isEmpty()) {
                log.warn("Permission creation failed: Permission name is required");
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Permission name is required");
            }
            if (permission.getResource() == null || permission.getAction() == null) {
                log.warn("Permission creation failed: Resource and action are required");
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Resource and action are required");
            }
            permission.setActive(true);
            permission.setDeleted(false);
            Permission createdPermission = permissionRepository.save(permission);
            log.info("Permission created successfully: {}", permission.getName());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<Permission>builder()
                            .status(SUCCESS)
                            .statusDescription("Permission created successfully")
                            .data(createdPermission)
                            .build());
        } catch (Exception e) {
            log.error("Permission creation failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to create permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Permission>> updatePermission(Long id, Permission permission) {
        try {
            Permission existing = permissionRepository.findByIdActive(id)
                    .orElseThrow(() -> new RuntimeException("Permission not found with ID: " + id));
            if (!existing.getName().equals(permission.getName()) && permissionRepository.findActiveByName(permission.getName()).isPresent()) {
                log.warn("Permission update failed: Permission name {} already exists", permission.getName());
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Permission name already exists: " + permission.getName());
            }
            existing.setName(permission.getName());
            existing.setResource(permission.getResource());
            existing.setAction(permission.getAction());
            existing.setDescription(permission.getDescription());
            existing.setActive(permission.isActive());
            Permission updatedPermission = permissionRepository.save(existing);
            log.info("Permission updated successfully: {}", permission.getName());
            return ResponseEntity.ok(ApiResponse.<Permission>builder()
                    .status("200 OK")
                    .statusDescription("Permission updated successfully")
                    .data(updatedPermission)
                    .build());
        } catch (RuntimeException e) {
            log.error("Permission update failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission update: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to update permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> deletePermission(Long id, String deletedBy) {
        try {
            if (!permissionRepository.existsByIdActive(id)) {
                log.warn("Permission deletion failed: Permission not found with ID: {}", id);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Permission not found with ID: " + id);
            }
            permissionRepository.softDeleteById(id, deletedBy);
            log.info("Permission soft deleted successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Permission soft deleted successfully")
                    .build());
        } catch (Exception e) {
            log.error("Permission deletion failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to delete permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> hardDeletePermission(Long id) {
        try {
            if (!permissionRepository.existsById(id)) {
                log.warn("Permission hard deletion failed: Permission not found with ID: {}", id);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Permission not found with ID: " + id);
            }
            permissionRepository.hardDeleteById(id);
            log.info("Permission hard deleted successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Permission permanently deleted")
                    .build());
        } catch (Exception e) {
            log.error("Permission hard deletion failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to hard delete permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Permission>> restorePermission(Long id, String restoredBy) {
        try {
            Permission permission = permissionRepository.findAllDeleted()
                    .stream()
                    .filter(p -> p.getId().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Deleted permission not found with ID: " + id));
            permissionRepository.restoreById(id, restoredBy);
            log.info("Permission restored successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<Permission>builder()
                    .status("200 OK")
                    .statusDescription("Permission restored successfully")
                    .data(permission)
                    .build());
        } catch (RuntimeException e) {
            log.error("Permission restoration failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission restoration: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to restore permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<Permission>> getPermissionById(Long id) {
        try {
            Permission permission = permissionRepository.findByIdActive(id)
                    .orElseThrow(() -> new RuntimeException("Permission not found with ID: " + id));
            log.info("Permission retrieved successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<Permission>builder()
                    .status("200 OK")
                    .statusDescription("Permission retrieved successfully")
                    .data(permission)
                    .build());
        } catch (RuntimeException e) {
            log.error("Permission retrieval failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during permission retrieval: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve permission: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<Permission>>> getAllPermissions() {
        try {
            List<Permission> permissions = permissionRepository.findAllActivePermissions();
            log.info("Retrieved {} active permissions", permissions.size());
            return ResponseEntity.ok(ApiResponse.<List<Permission>>builder()
                    .status("200 OK")
                    .statusDescription("Permissions retrieved successfully")
                    .data(permissions)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve permissions: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve permissions: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<List<Permission>>> getAllDeletedPermissions() {
        try {
            List<Permission> deletedPermissions = permissionRepository.findAllDeleted();
            log.info("Retrieved {} deleted permissions", deletedPermissions.size());
            return ResponseEntity.ok(ApiResponse.<List<Permission>>builder()
                    .status("200 OK")
                    .statusDescription("Deleted permissions retrieved successfully")
                    .data(deletedPermissions)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve deleted permissions: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve deleted permissions: " + e.getMessage());
        }
    }
}
