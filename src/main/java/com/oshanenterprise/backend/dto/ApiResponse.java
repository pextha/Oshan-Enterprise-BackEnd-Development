package com.oshanenterprise.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@Data
@Builder
@AllArgsConstructor
public class ApiResponse<T> {
    private String status;
    private String statusDescription;
    private T data;
    private Long total;

    public ApiResponse(String status, String statusDescription) {
        this.status = status;
        this.statusDescription = statusDescription;
    }

    public static <T> ResponseEntity<ApiResponse<T>> success() {
        return ResponseEntity.ok(new ApiResponse<>("200 OK", "Request successful"));
    }

    public static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus httpStatus, String errorStatus, String message) {
        return ResponseEntity.status(httpStatus).body(new ApiResponse<>(errorStatus, message));
    }
}
