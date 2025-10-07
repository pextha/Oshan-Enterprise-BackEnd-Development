package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.RolePermission;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface RolePermissionService {

    ResponseEntity<ApiResponse<RolePermission>> assignPermissionToRole(Long roleId, Long permissionId, String createdBy);

    ResponseEntity<ApiResponse<String>> removePermissionFromRole(Long roleId, Long permissionId, String deletedBy);

    ResponseEntity<ApiResponse<List<RolePermission>>> getPermissionsForRole(Long roleId);

    ResponseEntity<ApiResponse<List<RolePermission>>> getRolesForPermission(Long permissionId);

    ResponseEntity<ApiResponse<String>> removeAllPermissionsFromRole(Long roleId, String deletedBy);

    ResponseEntity<ApiResponse<RolePermission>> restoreRolePermission(Long roleId, Long permissionId, String restoredBy);
}