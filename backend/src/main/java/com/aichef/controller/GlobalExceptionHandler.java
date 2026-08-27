package com.aichef.controller;

import com.aichef.service.ChefAgentService.AiUpstreamException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handle(Exception exception) {
        HttpStatus status = exception instanceof IllegalArgumentException
                || exception instanceof ConstraintViolationException
                ? HttpStatus.BAD_REQUEST
                : exception instanceof AiUpstreamException
                ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.INTERNAL_SERVER_ERROR;
        String message = exception.getMessage();
        if (message == null || message.isBlank()) message = "服务暂时不可用，请稍后重试";
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
