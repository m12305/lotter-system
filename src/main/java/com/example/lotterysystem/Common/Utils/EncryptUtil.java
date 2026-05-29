package com.example.lotterysystem.Common.Utils;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.AES;

import java.nio.charset.StandardCharsets;

public class EncryptUtil {


    private final static byte[] KET = "123456789abcedfg".getBytes(StandardCharsets.UTF_8);

    private static final AES aes = SecureUtil.aes(KET);

    //加密
    public static String encoderPhoneNumberOrEmail(String originalValue){
        return aes.encryptHex(originalValue);
    }

    //解密
    public static String decoderPhoneNumberOrEmail(String maskedValue){
        return aes.decryptStr(maskedValue);
    }

    //密码加密
    public static String encoderPassword(String password){
        return DigestUtil.sha256Hex(password);
    }


}
