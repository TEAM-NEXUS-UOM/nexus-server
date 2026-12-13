package com.nexus.nexus_server.common.exception;


import com.nexus.nexus_server.common.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse>handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request
    ){
        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You are not authorized to perform this operation",
                request
        );
    }

    private ResponseEntity<ApiErrorResponse>buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request
    ){

        ApiErrorResponse response = new ApiErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(response);
    }

}
