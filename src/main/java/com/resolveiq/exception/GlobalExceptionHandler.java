package com.resolveiq.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.ServletWebRequest;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler
        extends ResponseEntityExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class
            );


    // ==========================================
    // 1. RESOURCE NOT FOUND
    // ==========================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(

            ResourceNotFoundException exception,

            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                exception.getMessage(),
                request.getRequestURI()
        );
    }


    // ==========================================
    // 2. BUSINESS RULE VIOLATION
    // ==========================================

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(

            BusinessRuleException exception,

            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                exception.getMessage(),
                request.getRequestURI()
        );
    }


    // ==========================================
    // 3. REQUEST BODY VALIDATION
    // ==========================================

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(

            MethodArgumentNotValidException exception,

            HttpHeaders headers,

            HttpStatusCode status,

            WebRequest request) {

        Map<String, String> validationErrors =
                new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        validationErrors.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        Map<String, Object> body = createErrorBody(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                getRequestPath(request)
        );

        body.put("validationErrors", validationErrors);

        return ResponseEntity
                .badRequest()
                .body(body);
    }


    // ==========================================
    // 4. SERVICE VALIDATION
    // ==========================================

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>>
            handleConstraintViolation(

            ConstraintViolationException exception,

            HttpServletRequest request) {

        Map<String, String> validationErrors =
                new LinkedHashMap<>();

        exception.getConstraintViolations()
                .forEach(violation ->
                        validationErrors.put(
                                violation.getPropertyPath().toString(),
                                violation.getMessage()
                        )
                );

        Map<String, Object> body = createErrorBody(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                request.getRequestURI()
        );

        body.put("validationErrors", validationErrors);

        return ResponseEntity
                .badRequest()
                .body(body);
    }


    // ==========================================
    // 5. INVALID REQUEST PARAMETER
    // ==========================================

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(

            MethodArgumentTypeMismatchException exception,

            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: "
                        + exception.getName(),
                request.getRequestURI()
        );
    }


    // ==========================================
    // 6. INVALID JSON REQUEST
    // ==========================================

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(

            HttpMessageNotReadableException exception,

            HttpHeaders headers,

            HttpStatusCode status,

            WebRequest request) {

        Map<String, Object> body = createErrorBody(
                HttpStatus.BAD_REQUEST,
                "Malformed JSON or invalid request field value",
                getRequestPath(request)
        );

        return ResponseEntity
                .badRequest()
                .body(body);
    }


    // ==========================================
    // 7. MISSING REQUEST PARAMETER
    // ==========================================

    @Override
    protected ResponseEntity<Object>
            handleMissingServletRequestParameter(

            MissingServletRequestParameterException exception,

            HttpHeaders headers,

            HttpStatusCode status,

            WebRequest request) {

        Map<String, Object> body = createErrorBody(
                HttpStatus.BAD_REQUEST,
                "Missing required parameter: "
                        + exception.getParameterName(),
                getRequestPath(request)
        );

        return ResponseEntity
                .badRequest()
                .body(body);
    }


    // ==========================================
    // 8. UNEXPECTED SERVER ERROR
    // ==========================================

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<Map<String,Object>> denied(HttpServletRequest request){return buildErrorResponse(HttpStatus.FORBIDDEN,"Access denied",request.getRequestURI());}

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<Map<String,Object>> status(org.springframework.web.server.ResponseStatusException e,HttpServletRequest request){return buildErrorResponse(HttpStatus.valueOf(e.getStatusCode().value()),e.getReason(),request.getRequestURI());}

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>>
            handleUnexpectedException(

            Exception exception,

            HttpServletRequest request) {

        logger.error(
                "Unexpected error processing request: {}",
                request.getRequestURI(),
                exception
        );

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected server error occurred",
                request.getRequestURI()
        );
    }


    // ==========================================
    // 9. ERROR RESPONSE HELPER
    // ==========================================

    private ResponseEntity<Map<String, Object>>
            buildErrorResponse(

            HttpStatus status,

            String message,

            String path) {

        return ResponseEntity
                .status(status)
                .body(
                        createErrorBody(
                                status,
                                message,
                                path
                        )
                );
    }


    // ==========================================
    // 10. ERROR BODY HELPER
    // ==========================================

    private Map<String, Object> createErrorBody(

            HttpStatus status,

            String message,

            String path) {

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "timestamp",
                LocalDateTime.now()
                        .withNano(0)
                        .toString()
        );

        body.put("status", status.value());

        body.put("error", status.getReasonPhrase());

        body.put("message", message);

        body.put("path", path);

        return body;
    }


    // ==========================================
    // 11. EXTRACT REQUEST PATH
    // ==========================================

    private String getRequestPath(WebRequest request) {

        if (request instanceof ServletWebRequest servletRequest) {

            return servletRequest
                    .getRequest()
                    .getRequestURI();
        }

        return request.getDescription(false);
    }
}