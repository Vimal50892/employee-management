package com.vvdn.ems.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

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

    private ResponseEntity<ErrorResponse> build(HttpStatus s, String msg, HttpServletRequest req, Map<String,String> fields){
        return ResponseEntity.status(s).body(new ErrorResponse(Instant.now(),s.value(),s.getReasonPhrase(),msg,req.getRequestURI(),fields));
    }

}
