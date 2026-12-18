package com.vvdn.ems.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> generalException(Exception ex,HttpServletRequest req){
        log.error("Unexpected error occurred while processing {} {}",req.getMethod(), req.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred",req,null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> lockFailureHandling(OptimisticLockingFailureException ex,HttpServletRequest req){
        return build(HttpStatus.CONFLICT,"Record was modified by another user.\nPlease refresh and try again",req,null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> badJson(HttpMessageNotReadableException ex,HttpServletRequest req){
        return build(HttpStatus.BAD_REQUEST,"Broken JSON",req,null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> invalidApiEndpoint(MethodArgumentTypeMismatchException ex,HttpServletRequest req){
        return build(HttpStatus.BAD_REQUEST,"Invalid API endpoint",req,null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> invalidUrl(NoResourceFoundException ex,HttpServletRequest req){
        return build(HttpStatus.NOT_FOUND,"Invalid URL",req,null);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(ResourceNotFoundException ex,HttpServletRequest req){
        return build(HttpStatus.NOT_FOUND,ex.getMessage(),req,null);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> conflict(DuplicateResourceException ex,HttpServletRequest req){
        return build(HttpStatus.CONFLICT,ex.getMessage(),req,null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> invalid(MethodArgumentNotValidException ex,HttpServletRequest req){
        Map<String,String> fields=new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe->fields.put(fe.getField(),fe.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST,"Validation failed",req,fields);
    }

    @ExceptionHandler(InvalidOperationException.class)
    public ResponseEntity<ErrorResponse> badRequest(InvalidOperationException ex, HttpServletRequest req){
        return build(HttpStatus.BAD_REQUEST,ex.getMessage(),req,null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> authentication(AuthenticationException ex,HttpServletRequest req){
        return build(HttpStatus.UNAUTHORIZED,"Invalid username or password",req,null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> accessDenied(AccessDeniedException ex,HttpServletRequest req){
        return build(HttpStatus.FORBIDDEN,"Access denied",req,null);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus s, String msg, HttpServletRequest req, Map<String,String> fields){
        return ResponseEntity.status(s).body(new ErrorResponse(Instant.now(),s.value(),s.getReasonPhrase(),msg,req.getRequestURI(),fields));
    }

}
