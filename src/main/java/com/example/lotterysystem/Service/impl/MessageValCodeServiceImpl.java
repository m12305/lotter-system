package com.example.lotterysystem.Service.impl;


import com.example.lotterysystem.Common.Exception.ServiceException;
import com.example.lotterysystem.Common.Utils.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class MessageValCodeServiceImpl implements com.example.lotterysystem.Service.MessageValCodeService {
    private static final Long VERIFICATION_CODE_TIMEOUT = 60L;
    private static final String VERIFICATION_CODE_TEMPLATE_CODE = "SMS_465324787";

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private SMSUtil smsUtil;

    @Override
    public void sendVerificationCode(String phoneNumber) {
        // 校验手机号
        if (!RegexUtil.checkMobile(phoneNumber)) {
            throw new ServiceException(500,"手机号格式错误");
        }
        // 生成随机验证码
        String code = CaptchaUtil.getCaptcha(4);
        // 发送验证码
        // {"code":"xxxx"}
        Map<String, String> map = new HashMap<>();
        map.put("code", code);
        smsUtil.sendMessage(
                VERIFICATION_CODE_TEMPLATE_CODE,
                phoneNumber,
                JacksonUtil.writeValueAsString(map));

        // 缓存验证码
        // 131xxxxxxxx: code
        redisUtil.storeMessageValCode(phoneNumber,code,VERIFICATION_CODE_TIMEOUT);

    }

    @Override
    public String getVerificationCode(String phoneNumber) {
        // 校验手机号
        if (!RegexUtil.checkMobile(phoneNumber)) {
            throw new ServiceException(500,"手机号格式错误");
        }
        //从内存中获取验证码并且删除
        return redisUtil.getMessageValCode(phoneNumber);
    }
}
