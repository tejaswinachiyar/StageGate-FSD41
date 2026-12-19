package com.fsd41.review.web;
import java.time.Instant;
import java.util.Map;
public record ApiResponse<T>(boolean success,int status,String code,String message,T data,Map<String,String> errors,Instant timestamp,String path){
    public static <T> ApiResponse<T> ok(T data){return new ApiResponse<>(true,200,"OK","Success",data,Map.of(),Instant.now(),null);}
    public static <T> ApiResponse<T> created(T data){return new ApiResponse<>(true,201,"CREATED","Created",data,Map.of(),Instant.now(),null);}
    public static ApiResponse<Void> error(int status,String code,String message,Map<String,String> errors,String path){
        return new ApiResponse<>(false,status,code,message,null,errors,Instant.now(),path);
    }
}
