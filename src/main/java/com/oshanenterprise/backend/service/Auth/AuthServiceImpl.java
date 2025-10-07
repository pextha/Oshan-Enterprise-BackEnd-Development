package com.oshanenterprise.backend.service.Auth;

import com.oshanenterprise.backend.dto.ApiResponse;
import com.oshanenterprise.backend.dto.Auth.*;
import com.oshanenterprise.backend.entity.Auth.Role;
import com.oshanenterprise.backend.entity.Auth.User;
import com.oshanenterprise.backend.entity.Auth.UserRole;
import com.oshanenterprise.backend.repository.Auth.RoleRepository;
import com.oshanenterprise.backend.repository.Auth.UserRepository;
import com.oshanenterprise.backend.repository.Auth.UserRepositoryCustom;
import com.oshanenterprise.backend.repository.Auth.UserRoleRepository;
import com.oshanenterprise.backend.security.JwtUtils;
import com.oshanenterprise.backend.utils.KeyBok;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.oshanenterprise.backend.utils.KeyBok.INITIAL_K;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final UserRepositoryCustom userRepositoryCustom;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    private final ConcurrentHashMap<String, ResetTokenData> resetTokenStore = new ConcurrentHashMap<>();
    private static final int TOKEN_EXPIRY_MINUTES = 5;

    @Override
    public ResponseEntity<ApiResponse<AuthResponse>> login(LoginRequest loginRequest) {
        try {
            log.info("Attempting login for email: {}", loginRequest.getEmail());
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()
                    )
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtUtils.generateToken(userDetails);
            log.info("Generated token for user {}: {}", userDetails.getUsername(), token);
            AuthResponse authResponse = new AuthResponse(token, "Login successful", LocalDateTime.now(), null);
            return ResponseEntity.ok(ApiResponse.<AuthResponse>builder()
                    .status("200 OK")
                    .statusDescription("Login successful")
                    .data(authResponse)
                    .build());
        } catch (Exception e) {
            log.error("Login failed for email {}: {}", loginRequest.getEmail(), e.getMessage());
            return ApiResponse.error(HttpStatus.UNAUTHORIZED, "401 Unauthorized", "Invalid email or password");
        }
    }

    @Override
    public ResponseEntity<ApiResponse<AuthResponse>> register(RegisterRequest registerRequest) {
        try {
            if (userRepositoryCustom.findByEmail(registerRequest.getEmail()).isPresent()) {
                log.warn("Registration failed: Email already exists: {}", registerRequest.getEmail());
                return ApiResponse.error(HttpStatus.CONFLICT, "409 Conflict", "Email already exists");
            }
            if (!registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
                log.warn("Registration failed: Passwords do not match for email: {}", registerRequest.getEmail());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Passwords do not match");
            }
            if (!isValidPhoneNumber(registerRequest.getPhoneNumber())) {
                log.warn("Registration failed: Invalid phone number for email: {}", registerRequest.getEmail());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid phone number format");
            }

            User user = User.builder()
                    .firstName(registerRequest.getFirstName())
                    .lastName(registerRequest.getLastName())
                    .email(registerRequest.getEmail())
                    .phoneNumber(registerRequest.getPhoneNumber())
                    .password(passwordEncoder.encode(registerRequest.getPassword()))
                    .status(INITIAL_K)
                    .createdAt(new Timestamp(System.currentTimeMillis()))
                    .createdBy("null")
                    .isVerified(false)
                    .build();

            userRepository.save(user);

//            Role role = roleRepository.findActiveByName("ADMIN")
//                    .orElseThrow(() -> new RuntimeException("Default role ADMIN not found"));

            Role role = Role.builder() // Temporary role assignment, replace with actual role fetching logic
                    .name("ADMIN")
                    .description("ADMIN role")
                    .createdAt(new Timestamp(System.currentTimeMillis()))
                    .createdBy("null")
                    .build();
            roleRepository.save(role);

            // Assign default USER role
            UserRole userRole = UserRole.builder()
                    .user(user)
                    .role(role) // Assuming Role entity or roleName field
                    .createdAt(new Timestamp(System.currentTimeMillis()))
                    .isActive(true)
                    .createdBy("null")
                    .build();
            userRoleRepository.save(userRole);

            log.info("User registered successfully: {}", registerRequest.getEmail());
            AuthResponse authResponse = new AuthResponse(null, "Registration successful", LocalDateTime.now(), null);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.<AuthResponse>builder()
                            .status("201 Created")
                            .statusDescription("Registration successful")
                            .data(authResponse)
                            .build());
        } catch (Exception e) {
            log.error("Registration failed for email {}: {}", registerRequest.getEmail(), e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to register user: " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<ApiResponse<String>> logout(String token) {
        try {
            if (token == null || token.isEmpty()) {
                log.warn("Logout failed: Invalid or empty token");
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Invalid token");
            }
            jwtUtils.blacklistToken(token);
            SecurityContextHolder.clearContext();
            log.info("User logged out successfully");
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Logged out successfully")
                    .build());
        } catch (Exception e) {
            log.error("Logout failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to logout: " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<ApiResponse<String>> sendPasswordResetEmail(PasswordResetRequest passwordResetRequest) {
        try {
            User user = userRepositoryCustom.findByEmail(passwordResetRequest.getEmail())
                    .orElseThrow(() -> new RuntimeException("User not found with email: " + passwordResetRequest.getEmail()));

            String token = UUID.randomUUID().toString();
            resetTokenStore.put(token, new ResetTokenData(user.getEmail(), LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES)));

            String resetUrl = "https://your-domain.com/reset-password?token=" + token;
            sendEmail(user.getEmail(), resetUrl);
            log.info("Password reset email sent to: {}", user.getEmail());
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Password reset email sent")
                    .build());
        } catch (RuntimeException e) {
            log.error("Password reset email failed for email {}: {}", passwordResetRequest.getEmail(), e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (MessagingException e) {
            log.error("Failed to send reset email to {}: {}", passwordResetRequest.getEmail(), e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to send reset email: " + e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during password reset for email {}: {}", passwordResetRequest.getEmail(), e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Unexpected error: " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<ApiResponse<String>> resetPassword(PasswordResetVerificationRequest passwordResetVerificationRequest) {
        try {
            ResetTokenData tokenData = resetTokenStore.get(passwordResetVerificationRequest.getToken());
            if (tokenData == null || tokenData.expiry.isBefore(LocalDateTime.now())) {
                resetTokenStore.remove(passwordResetVerificationRequest.getToken());
                log.warn("Password reset failed: Invalid or expired token");
                return ApiResponse.error(HttpStatus.GONE, "410 Gone", "Invalid or expired reset token");
            }

            if (!passwordResetVerificationRequest.getNewPassword().equals(passwordResetVerificationRequest.getConfirmPassword())) {
                log.warn("Password reset failed: Passwords do not match for token: {}", passwordResetVerificationRequest.getToken());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Passwords do not match");
            }

            User user = userRepositoryCustom.findByEmail(tokenData.email)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            user.setPassword(passwordEncoder.encode(passwordResetVerificationRequest.getNewPassword()));
            user.setStatus(KeyBok.ACTIVE_K);
            userRepository.save(user);
            resetTokenStore.remove(passwordResetVerificationRequest.getToken());
            log.info("Password reset successful for user: {}", tokenData.email);
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Password reset successful")
                    .build());
        } catch (RuntimeException e) {
            log.error("Password reset failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during password reset: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to reset password: " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<ApiResponse<String>> updatePassword(UpdatePasswordRequest updatePasswordRequest) {
        try {
            User user = userRepositoryCustom.findByEmail(updatePasswordRequest.getEmail())
                    .orElseThrow(() -> new RuntimeException("User not found with email: " + updatePasswordRequest.getEmail()));

            if (user.getStatus().equals(KeyBok.BLOCK_K)) {
                log.warn("Password update failed: User is blocked: {}", updatePasswordRequest.getEmail());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "User is blocked");
            }

            if (!passwordEncoder.matches(updatePasswordRequest.getCurrentPassword(), user.getPassword())) {
                log.warn("Password update failed: Incorrect current password for email: {}", updatePasswordRequest.getEmail());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "Current password is incorrect");
            }

            if (!updatePasswordRequest.getNewPassword().equals(updatePasswordRequest.getConfirmPassword())) {
                log.warn("Password update failed: New passwords do not match for email: {}", updatePasswordRequest.getEmail());
                return ApiResponse.error(HttpStatus.BAD_REQUEST, "400 Bad Request", "New passwords do not match");
            }

            user.setPassword(passwordEncoder.encode(updatePasswordRequest.getNewPassword()));
            user.setStatus(KeyBok.ACTIVE_K);
            userRepository.save(user);
            log.info("Password updated successfully for user: {}", updatePasswordRequest.getEmail());
            return ResponseEntity.ok(ApiResponse.<String>builder()
                    .status("200 OK")
                    .statusDescription("Password updated successfully")
                    .build());
        } catch (RuntimeException e) {
            log.error("Password update failed: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.NOT_FOUND, "404 Not Found", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during password update: {}", e.getMessage());
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, "500 Internal Server Error", "Failed to update password: " + e.getMessage());
        }
    }

    private void sendEmail(String to, String resetUrl) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setTo(to);
        helper.setSubject("Password Reset Request");
        helper.setText(
                "<h1>Password Reset</h1>" +
                        "<p>Click the link below to reset your password:</p>" +
                        "<a href=\"" + resetUrl + "\">Reset Password</a>" +
                        "<p>This link will expire in " + TOKEN_EXPIRY_MINUTES + " minutes.</p>",
                true
        );
        mailSender.send(message);
    }

    private boolean isValidPhoneNumber(String phoneNumber) {
        return phoneNumber != null && phoneNumber.matches("^\\+?\\d{10,12}$");
    }

    private static class ResetTokenData {
        String email;
        LocalDateTime expiry;

        ResetTokenData(String email, LocalDateTime expiry) {
            this.email = email;
            this.expiry = expiry;
        }
    }
}