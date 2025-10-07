package com.oshanenterprise.backend.controller.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.dto.Auth.*;
import com.oshanenterprise.backend.service.Auth.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest) {
        return authService.login(loginRequest);
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest registerRequest) {
        return authService.register(registerRequest);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(
            @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
        return authService.logout(token);
    }

    @PostMapping("/password/reset")
    public ResponseEntity<ApiResponse<String>> sendPasswordResetEmail(
            @Valid @RequestBody PasswordResetRequest passwordResetRequest) {
        return authService.sendPasswordResetEmail(passwordResetRequest);
    }

    @PostMapping("/password/reset/verify")
    public ResponseEntity<ApiResponse<String>> resetPassword(
            @Valid @RequestBody PasswordResetVerificationRequest passwordResetVerificationRequest) {
        return authService.resetPassword(passwordResetVerificationRequest);
    }

    @PostMapping("/password/update")
    public ResponseEntity<ApiResponse<String>> updatePassword(
            @Valid @RequestBody UpdatePasswordRequest updatePasswordRequest) {
        return authService.updatePassword(updatePasswordRequest);
    }
}