package com.example.lotterysystem.Common.Exception;


import com.example.lotterysystem.Common.Utils.Result;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

@ControllerAdvice
@ResponseBody
public class ErrorException {

    @ExceptionHandler(value = ServiceException.class)
    public Object serviceHandler(ServiceException serviceException){
        return Result.error(serviceException.getCode(),serviceException.getMessage());
    }

    @ExceptionHandler
    public Object handler(Exception e) {
        //配合统一结果返回，当发生异常时，返回统一结果 状态码＋错误信息＋null
        return Result.error(e.getMessage());
    }

}
