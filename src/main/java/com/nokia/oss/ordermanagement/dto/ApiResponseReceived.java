package com.nokia.oss.ordermanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponseReceived<T> {
    
    private boolean success;
    private String message;
    private T data;
    private String timestamp;
    
    public static <T> ApiResponseReceived<T> success(T data) {
        return new ApiResponseReceived<>(true, "Success", data, LocalDateTime.now().toString());
    }
    
    public static <T> ApiResponseReceived<T> success(String message, T data) {
        return new ApiResponseReceived<>(true, message, data, LocalDateTime.now().toString());
    }
    
    public static <T> ApiResponseReceived<T> error(String message) {
        return new ApiResponseReceived<>(false, message, null, LocalDateTime.now().toString());
    }
}