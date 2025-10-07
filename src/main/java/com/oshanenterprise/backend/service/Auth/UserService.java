package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.dto.Auth.CreateUserRequest;
import com.oshanenterprise.backend.dto.Auth.UserResponse;
import com.oshanenterprise.backend.entity.Auth.User;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface UserService {

    ResponseEntity<ApiResponse<User>> createUser(CreateUserRequest createUserRequest);

    ResponseEntity<ApiResponse<User>> updateUser(Long id, User user);

    ResponseEntity<ApiResponse<String>> deleteUser(Long id);

    ResponseEntity<ApiResponse<UserResponse>> getUserById(Long id);

    ResponseEntity<ApiResponse<List<User>>> getAllUsers();

    ResponseEntity<ApiResponse<List<String>>> getAllRoles();

    ResponseEntity<ApiResponse<String>> blockUser(Long id);

    ResponseEntity<ApiResponse<String>> unblockUser(Long id);

    ResponseEntity<ApiResponse<String>> resetUserPassword(Long id);
}