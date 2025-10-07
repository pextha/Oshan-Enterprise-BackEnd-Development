package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.entity.Auth.UserRole;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface UserRoleService {

    ResponseEntity<ApiResponse<UserRole>> assignRoleToUser(Long userId, Long roleId, String createdBy);

    ResponseEntity<ApiResponse<String>> removeRoleFromUser(Long userId, Long roleId, String deletedBy);

    ResponseEntity<ApiResponse<List<UserRole>>> getRolesForUser(Long userId);

    ResponseEntity<ApiResponse<List<UserRole>>> getUsersForRole(Long roleId);

    ResponseEntity<ApiResponse<String>> removeAllRolesFromUser(Long userId, String deletedBy);

    ResponseEntity<ApiResponse<UserRole>> restoreUserRole(Long userId, Long roleId, String restoredBy);
}
