package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.dto.Auth.CreateUserRequest;
import com.oshanenterprise.backend.dto.Auth.UserResponse;
import com.oshanenterprise.backend.entity.Auth.User;
import com.oshanenterprise.backend.repository.Auth.UserRepository;
import com.oshanenterprise.backend.repository.Auth.UserRepositoryCustom;
import com.oshanenterprise.backend.utils.KeyBok;
import com.oshanenterprise.backend.utils.RoleEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserRepositoryCustom userRepositoryCustom;

    @Value("${app.default-password}")
    private String defaultPassword;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<User>> createUser(CreateUserRequest createUserRequest) {
        try {
            // Validate email
            if (userRepositoryCustom.findByEmail(createUserRequest.getEmail()).isPresent()) {
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Email already exists");
            }
            // Validate phone number
            if (createUserRequest.getPhoneNumber() == null || !createUserRequest.getPhoneNumber().matches("^\\+?\\d{10,12}$")) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid phone number format");
            }
            // Validate role
            try {
                RoleEnum.valueOf(createUserRequest.getRole());
            } catch (IllegalArgumentException e) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid role. Must be one of: " + Arrays.toString(RoleEnum.values()));
            }
            // Validate status
            if (createUserRequest.getStatus() == null || !List.of(KeyBok.INITIAL_K, KeyBok.ACTIVE_K, KeyBok.BLOCK_K).contains(createUserRequest.getStatus())) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid status. Must be INITIAL, ACTIVE, or BLOCK");
            }

            User user = User.builder()
                    .firstName(createUserRequest.getFirstName())
                    .lastName(createUserRequest.getLastName())
                    .email(createUserRequest.getEmail())
                    .phoneNumber(createUserRequest.getPhoneNumber())
                    .password(passwordEncoder().encode(defaultPassword))
                    .status(KeyBok.INITIAL_K)
                    .isVerified(false)

                    .build();

            User createdUser = userRepository.save(user);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<User>builder()
                            .status("201 Created")
                            .statusDescription("User created successfully")
                            .data(createdUser)
                            .build());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to create user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<User>> updateUser(Long id, User user) {
        try {
            User existing = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
            if (!existing.getEmail().equals(user.getEmail()) && userRepositoryCustom.findByEmail(user.getEmail()).isPresent()) {
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Email already exists");
            }
            if (user.getPhoneNumber() != null && !user.getPhoneNumber().matches("^\\+?\\d{10,12}$")) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid phone number format");
            }
            existing.setFirstName(user.getFirstName());
            existing.setLastName(user.getLastName());
            existing.setEmail(user.getEmail());
            existing.setPhoneNumber(user.getPhoneNumber());
            existing.setUserRoles(user.getUserRoles());
            existing.setStatus(user.getStatus());
            User updatedUser = userRepository.save(existing);
            return ResponseEntity.ok(ApiResponse.<User>builder()
                    .status("200 OK")
                    .statusDescription("User updated successfully")
                    .data(updatedUser)
                    .build());
        } catch (RuntimeException e) {
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to update user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> deleteUser(Long id) {
        try {
            if (!userRepository.existsById(id)) {
                return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", "User not found with ID: " + id);
            }
            userRepository.deleteById(id);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("User deleted successfully")
                    .build());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to delete user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(Long id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
            UserResponse userResponse = new UserResponse();
            userResponse.setId(user.getId());
            userResponse.setFirstName(user.getFirstName());
            userResponse.setLastName(user.getLastName());
            userResponse.setEmail(user.getEmail());
            userResponse.setPhoneNumber(user.getPhoneNumber());
            userResponse.setRole(user.getUserRoles().toString());
            userResponse.setStatus(user.getStatus());
            userResponse.setIsVerified(user.isVerified());

            return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                    .status("200 OK")
                    .statusDescription("User retrieved successfully")
                    .data(userResponse)
                    .build());
        } catch (RuntimeException e) {
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        try {
            List<User> users = userRepository.findAll();
            return ResponseEntity.ok(ApiResponse.<List<User>>builder()
                    .status("200 OK")
                    .statusDescription("Users retrieved successfully")
                    .data(users)
                    .build());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve users: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<List<String>>> getAllRoles() {
        try {
            List<String> roles = Arrays.stream(RoleEnum.values())
                    .map(Enum::name)
                    .toList();
            return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                    .status(KeyBok.SUCCESS)
                    .statusDescription("Roles retrieved successfully")
                    .data(roles)
                    .build());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to retrieve roles: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> blockUser(Long id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
            if (user.getStatus().equals(KeyBok.BLOCK_K)) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "User is already blocked");
            }
            user.setStatus(KeyBok.BLOCK_K);
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("User blocked successfully")
                    .build());
        } catch (RuntimeException e) {
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to block user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> unblockUser(Long id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
            if (user.getStatus().equals(KeyBok.ACTIVE_K)) {
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "User is already active");
            }
            user.setStatus(KeyBok.ACTIVE_K);
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("User unblocked successfully")
                    .build());
        } catch (RuntimeException e) {
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to unblock user: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public ResponseEntity<ApiResponse<String>> resetUserPassword(Long id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
            user.setPassword(passwordEncoder().encode(defaultPassword));
            user.setStatus(KeyBok.PASSWORD_RESET_K);
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("User password reset to default")
                    .build());
        } catch (RuntimeException e) {
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to reset user password: " + e.getMessage());
        }
    }

    private PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}