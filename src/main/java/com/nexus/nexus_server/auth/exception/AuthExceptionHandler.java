
package com.nexus.nexus_server.auth.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthExceptionHandler {
//handling 401
    @ExceptionHandler({
            BadCredentialsException.class,
            DisabledException.class,
            LockedException.class
    })
    public ResponseEntity<Map<String, String>> handleAuth(
            AuthenticationException ex
    ) {
        String message = "Invalid email or password";

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", message));
    }
//handling 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            MethodArgumentNotValidException exception)
            {

                Map<String, String> errorsMap = new HashMap<>();
                var errors = exception.getBindingResult().getFieldErrors();
                for (var error : errors) {
                    errorsMap.put(error.getField(), error.getDefaultMessage());

                }

                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body(errorsMap);
    }

}
