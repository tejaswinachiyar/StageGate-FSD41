package com.fsd41.review.web;
import org.springframework.http.HttpStatus;
public final class ApiProblem extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    public ApiProblem(HttpStatus status,String code,String message){super(message);this.status=status;this.code=code;}
    public HttpStatus status(){return status;}
    public String code(){return code;}
    public static ApiProblem bad(String code,String message){return new ApiProblem(HttpStatus.BAD_REQUEST,code,message);}
    public static ApiProblem forbidden(String message){return new ApiProblem(HttpStatus.FORBIDDEN,"FORBIDDEN",message);}
    public static ApiProblem missing(String message){return new ApiProblem(HttpStatus.NOT_FOUND,"NOT_FOUND",message);}
    public static ApiProblem conflict(String code,String message){return new ApiProblem(HttpStatus.CONFLICT,code,message);}
    public static ApiProblem unauthenticated(String message){return new ApiProblem(HttpStatus.UNAUTHORIZED,"UNAUTHENTICATED",message);}
}
