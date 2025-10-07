package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Role;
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
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Role>> createRole(Role role) {
        try {
            if (roleRepository.findActiveByName(role.getName()).isPresent()) {
                log.warn("Role creation failed: Role {} already exists", role.getName());
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Role already exists: " + role.getName());
            }
            if (role.getName() == null || role.getName().trim().isEmpty()) {
                log.warn("Role creation failed: Role name is required");
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Role name is required");
            }
            role.setActive(true);
            role.setDeleted(false);
            Role createdRole = roleRepository.save(role);
            log.info("Role created successfully: {}", role.getName());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<Role>builder()
                            .status("201 Created")
                            .statusDescription("Role created successfully")
                            .data(createdRole)
                            .build());
        } catch (Exception e) {
            log.error("Role creation failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to create role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Role>> updateRole(Long id, Role role) {
        try {
            Role existing = roleRepository.findByIdActive(id)
                    .orElseThrow(() -> new RuntimeException("Role not found with ID: " + id));
            if (!existing.getName().equals(role.getName()) && roleRepository.findActiveByName(role.getName()).isPresent()) {
                log.warn("Role update failed: Role name {} already exists", role.getName());
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Role name already exists: " + role.getName());
            }
            existing.setName(role.getName());
            existing.setDescription(role.getDescription());
            existing.setActive(role.isActive());
            Role updatedRole = roleRepository.save(existing);
            log.info("Role updated successfully: {}", role.getName());
            return ResponseEntity.ok(ApiResponse.<Role>builder()
                    .status("200 OK")
                    .statusDescription("Role updated successfully")
                    .data(updatedRole)
                    .build());
        } catch (RuntimeException e) {
            log.error("Role update failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role update: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to update role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> deleteRole(Long id, String deletedBy) {
        try {
            if (!roleRepository.existsByIdActive(id)) {
                log.warn("Role deletion failed: Role not found with ID: {}", id);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Role not found with ID: " + id);
            }
            roleRepository.softDeleteById(id, deletedBy);
            log.info("Role soft deleted successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Role soft deleted successfully")
                    .build());
        } catch (Exception e) {
            log.error("Role deletion failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to delete role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> hardDeleteRole(Long id) {
        try {
            if (!roleRepository.existsById(id)) {
                log.warn("Role hard deletion failed: Role not found with ID: {}", id);
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "Role not found with ID: " + id);
            }
            roleRepository.hardDeleteById(id);
            log.info("Role hard deleted successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Role permanently deleted")
                    .build());
        } catch (Exception e) {
            log.error("Role hard deletion failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to hard delete role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<Role>> restoreRole(Long id, String restoredBy) {
        try {
            Role role = roleRepository.findAllDeleted()
                    .stream()
                    .filter(r -> r.getId().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Deleted role not found with ID: " + id));
            roleRepository.restoreById(id, restoredBy);
            log.info("Role restored successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<Role>builder()
                    .status("200 OK")
                    .statusDescription("Role restored successfully")
                    .data(role)
                    .build());
        } catch (RuntimeException e) {
            log.error("Role restoration failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role restoration: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to restore role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<Role>> getRoleById(Long id) {
        try {
            Role role = roleRepository.findByIdActive(id)
                    .orElseThrow(() -> new RuntimeException("Role not found with ID: " + id));
            log.info("Role retrieved successfully: ID {}", id);
            return ResponseEntity.ok(ApiResponse.<Role>builder()
                    .status("200 OK")
                    .statusDescription("Role retrieved successfully")
                    .data(role)
                    .build());
        } catch (RuntimeException e) {
            log.error("Role retrieval failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during role retrieval: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve role: " + e.getMessage());
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Override
    public ResponseEntity<ApiResponse<List<Role>>> getAllRoles() {
        try {
            List<Role> roles = roleRepository.findAllActive();
            log.info("Retrieved {} active roles", roles.size());
            return ResponseEntity.ok(ApiResponse.<List<Role>>builder()
                    .status("200 OK")
                    .statusDescription("Roles retrieved successfully")
                    .data(roles)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve roles: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve roles: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<List<Role>>> getAllDeletedRoles() {
        try {
            List<Role> deletedRoles = roleRepository.findAllDeleted();
            log.info("Retrieved {} deleted roles", deletedRoles.size());
            return ResponseEntity.ok(ApiResponse.<List<Role>>builder()
                    .status("200 OK")
                    .statusDescription("Deleted roles retrieved successfully")
                    .data(deletedRoles)
                    .build());
        } catch (Exception e) {
            log.error("Failed to retrieve deleted roles: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve deleted roles: " + e.getMessage());
        }
    }
}
