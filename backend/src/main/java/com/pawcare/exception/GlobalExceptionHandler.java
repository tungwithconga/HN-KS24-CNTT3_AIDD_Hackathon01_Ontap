package com.pawcare.exception;
import com.pawcare.dto.ApiErrorResponse;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice public class GlobalExceptionHandler {
 @ExceptionHandler(ApiException.class) public ResponseEntity<ApiErrorResponse> handle(ApiException ex){return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(ex.getMessage()));}
 @ExceptionHandler(HttpMessageNotReadableException.class) public ResponseEntity<ApiErrorResponse> malformed(HttpMessageNotReadableException ex){return ResponseEntity.badRequest().body(new ApiErrorResponse("Invalid JSON payload"));}
 @ExceptionHandler(Exception.class) public ResponseEntity<ApiErrorResponse> unexpected(Exception ex){return ResponseEntity.status(500).body(new ApiErrorResponse("Internal server error"));}
}
