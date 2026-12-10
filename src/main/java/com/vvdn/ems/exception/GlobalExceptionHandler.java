package com.vvdn.ems.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.naming.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log= LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> generalException(Exception ex,HttpServletRequest req){
        log.error("Unexpected error occurred while processing {} {}",req.getMethod(), req.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred",req,null);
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
