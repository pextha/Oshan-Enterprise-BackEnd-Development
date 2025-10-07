package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.dto.Auth.*;
import org.springframework.http.ResponseEntity;

public interface AuthService {

    ResponseEntity<ApiResponse<AuthResponse>> login(LoginRequest loginRequest);

    ResponseEntity<ApiResponse<AuthResponse>> register(RegisterRequest registerRequest);

    ResponseEntity<ApiResponse<String>> logout(String token);

    ResponseEntity<ApiResponse<String>> sendPasswordResetEmail(PasswordResetRequest passwordResetRequest);

    ResponseEntity<ApiResponse<String>> resetPassword(PasswordResetVerificationRequest passwordResetVerificationRequest);

    ResponseEntity<ApiResponse<String>> updatePassword(UpdatePasswordRequest updatePasswordRequest);
}