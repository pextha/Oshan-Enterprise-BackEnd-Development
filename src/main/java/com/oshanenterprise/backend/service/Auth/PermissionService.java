package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Permission;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface PermissionService {

    ResponseEntity<ApiResponse<Permission>> createPermission(Permission permission);

    ResponseEntity<ApiResponse<Permission>> updatePermission(Long id, Permission permission);

    ResponseEntity<ApiResponse<String>> deletePermission(Long id, String deletedBy);

    ResponseEntity<ApiResponse<String>> hardDeletePermission(Long id);

    ResponseEntity<ApiResponse<Permission>> restorePermission(Long id, String restoredBy);

    ResponseEntity<ApiResponse<Permission>> getPermissionById(Long id);

    ResponseEntity<ApiResponse<List<Permission>>> getAllPermissions();

    ResponseEntity<ApiResponse<List<Permission>>> getAllDeletedPermissions();
}
