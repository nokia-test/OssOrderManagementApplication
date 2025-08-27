// ============================================================================
// GLOBAL EXCEPTION HANDLER
// ============================================================================

package com.nokia.oss.ordermanagement.exception;

import com.nokia.oss.ordermanagement.dto.ApiResponseReceived;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleOrderNotFound(OrderNotFoundException ex) {
        logger.error("Order not found", ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponseReceived.error(ex.getMessage()));
    }

    @ExceptionHandler(InvalidOrderStateException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleInvalidOrderState(InvalidOrderStateException ex) {
        logger.error("Invalid order state", ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponseReceived.error(ex.getMessage()));
    }

    @ExceptionHandler(ProvisioningException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleProvisioningException(ProvisioningException ex) {
        logger.error("Provisioning error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponseReceived.error("Provisioning failed: " + ex.getMessage()));
    }

    @ExceptionHandler(NspApiException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleNspApiException(NspApiException ex) {
        logger.error("NSP API error", ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ApiResponseReceived.error("NSP API error: " + ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleAccessDenied(AccessDeniedException ex) {
        logger.error("Access denied", ex);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponseReceived.error("Access denied: " + ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        logger.error("Validation errors: {}", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponseReceived.error("Validation failed: " + errors.toString()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponseReceived<Object>> handleGenericException(Exception ex) {
        logger.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponseReceived.error("Internal server error: " + ex.getMessage()));
    }
}