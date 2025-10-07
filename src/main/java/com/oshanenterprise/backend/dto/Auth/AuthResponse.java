package com.oshanenterprise.backend.dto.Auth;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String message;
    private LocalDateTime time;
    private String error;
}
