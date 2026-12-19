package com.fsd41.review.web;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice
public class GlobalErrors {
    private ResponseEntity<ApiResponse<Void>> error(HttpStatus status,String code,String message,Map<String,String> fields,HttpServletRequest req){
        return ResponseEntity.status(status).body(ApiResponse.error(status.value(),code,message,fields,req.getRequestURI()));
    }
    @ExceptionHandler(ApiProblem.class) public ResponseEntity<ApiResponse<Void>> problem(ApiProblem e,HttpServletRequest req){return error(e.status(),e.code(),e.getMessage(),Map.of(),req);}
    @ExceptionHandler(MethodArgumentNotValidException.class) public ResponseEntity<ApiResponse<Void>> valid(MethodArgumentNotValidException e,HttpServletRequest req){
        Map<String,String> fields=new LinkedHashMap<>();e.getBindingResult().getFieldErrors().forEach(f->fields.put(f.getField(),f.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST,"VALIDATION_FAILED","Check the submitted values",fields,req);
    }
    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class,IllegalArgumentException.class})
    public ResponseEntity<ApiResponse<Void>> invalid(Exception e,HttpServletRequest req){return error(HttpStatus.BAD_REQUEST,"INVALID_INPUT","Malformed or unsupported input",Map.of(),req);}
    @ExceptionHandler(OptimisticLockingFailureException.class) public ResponseEntity<ApiResponse<Void>> lock(Exception e,HttpServletRequest req){return error(HttpStatus.CONFLICT,"CONCURRENT_MODIFICATION","The record changed. Reload it and try again.",Map.of(),req);}
    @ExceptionHandler(DuplicateKeyException.class) public ResponseEntity<ApiResponse<Void>> duplicate(Exception e,HttpServletRequest req){return error(HttpStatus.CONFLICT,"DUPLICATE","A unique value already exists",Map.of(),req);}
    @ExceptionHandler(DataAccessException.class) public ResponseEntity<ApiResponse<Void>> database(Exception e,HttpServletRequest req){
        LoggerFactory.getLogger(getClass()).error("Database operation failed",e);
        return error(HttpStatus.SERVICE_UNAVAILABLE,"DATABASE_ERROR","Database operation failed; retry later",Map.of(),req);
    }
    @ExceptionHandler(Exception.class) public ResponseEntity<ApiResponse<Void>> unexpected(Exception e,HttpServletRequest req){
        LoggerFactory.getLogger(getClass()).error("Unhandled server error",e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR,"INTERNAL_ERROR","Unexpected server error",Map.of(),req);
    }
}
