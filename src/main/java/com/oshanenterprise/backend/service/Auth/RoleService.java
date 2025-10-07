package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.Role;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface RoleService {

    ResponseEntity<ApiResponse<Role>> createRole(Role role);

    ResponseEntity<ApiResponse<Role>> updateRole(Long id, Role role);

    ResponseEntity<ApiResponse<String>> deleteRole(Long id, String deletedBy);

    ResponseEntity<ApiResponse<String>> hardDeleteRole(Long id);

    ResponseEntity<ApiResponse<Role>> restoreRole(Long id, String restoredBy);

    ResponseEntity<ApiResponse<Role>> getRoleById(Long id);

    ResponseEntity<ApiResponse<List<Role>>> getAllRoles();

    ResponseEntity<ApiResponse<List<Role>>> getAllDeletedRoles();
}
