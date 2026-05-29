package com.example.lotterysystem.Common.Utils;

import com.example.lotterysystem.Common.enums.ResultCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private int code;
    private String message;
    private T data;

//    public enum resultCode{
//        SUCCESS(200,"成功"),
//        ERROR(500,"系统异常"),
//        ;
//        private final Integer code;
//        private final String message;
//
//        public String getMessage() {
//            return message;
//        }
//        public Integer getCode() {
//            return code;
//        }
//        resultCode(Integer code,String message) {
//            this.code = code;
//            this.message = message;
//        }
//    }

    public static <T> Result<T> success(String message,T data){
        return new Result<T>(ResultCode.SUCCESS.getCode(),message,data);
    }

    public static <T> Result<T> error(String message){
        return new Result<T>(ResultCode.ERROR.getCode(),message,null);
    }

    public static <T> Result<T> error(Integer code,String message){
        return new Result<T>(code ,message,null);
    }

}
