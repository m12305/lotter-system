package com.example.lotterysystem.Common.Utils;

import lombok.Getter;

@Getter
public enum Identity {
    ADMIN("管理员","admin"),
    NORMAL("普通用户","normal"),
    ;

    private String identity;
    private String msg;

    Identity(){}
    Identity(String msg,String identity){
        this.identity = identity;
        this.msg = msg;
    }
}
