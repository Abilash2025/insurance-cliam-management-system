package com.icms.customer.dto.response;

import java.time.LocalDateTime;

public class ApiResponse<T> {

	private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    private ApiResponse() {
    }
    
    public static <T> ApiResponse<T> success(
            String message,
            T data) {

        ApiResponse<T> response = new ApiResponse<>();

        response.success = true;
        response.message = message;
        response.data = data;
        response.timestamp = LocalDateTime.now();

        return response;
    }
    
    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
