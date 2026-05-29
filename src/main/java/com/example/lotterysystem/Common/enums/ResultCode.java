package com.example.lotterysystem.Common.enums;

public enum ResultCode {
    SUCCESS(200,"成功"),
    ERROR(500,"系统异常"),
    ;
    private final Integer code;
    private final String message;

    public String getMessage() {
        return message;
    }
    public Integer getCode() {
        return code;
    }
    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
