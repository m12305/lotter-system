package com.example.lotterysystem.Common.Utils;


import ch.qos.logback.classic.spi.EventArgUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RedisUtil {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final String PRE_MESSAGE = "message_code:";
    private final String TOKEN_PRE = "token:";


    //存储短信验证码
    public void storeMessageValCode(String phoneNumber,String code,Long expireTime){
        String key = PRE_MESSAGE+phoneNumber;
        stringRedisTemplate.opsForValue().set(key,code,expireTime,TimeUnit.SECONDS);
    }

    //获取验证码，并且删除
    public String getMessageValCode(String phoneNumber){

        String key = PRE_MESSAGE+phoneNumber;
        String s = stringRedisTemplate.opsForValue().get(key);
        stringRedisTemplate.delete(key);
        return s;
    }


    public void storeToken(String token, Long userId, String username, long expireSeconds) {
        String key = TOKEN_PRE + token;
        TokenInfo tokenInfo = new TokenInfo(userId, username);
        try {
            String value = objectMapper.writeValueAsString(tokenInfo);
            stringRedisTemplate.opsForValue().set(key, value, expireSeconds, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.error("[Redis令牌存储失败 {} {}]", token, e.getMessage());
        }
    }


    public Long getUserIdByAuthorization(String authorization) {
        // 1. 获取原生的token
        String token = authorization;
        String key = TOKEN_PRE + token;
        String value = stringRedisTemplate.opsForValue().get(key);
        try {
            TokenInfo tokenInfo = objectMapper.readValue(value, TokenInfo.class);
            return tokenInfo.userId;
        } catch (JsonProcessingException e) {
            log.error("redis读取失败 {} {}", token, e.getMessage());
        }
        return null;
    }


    public void removeAuthorization(String authorization) {
        // 1. 获取原生的token
        String token = authorization;
        // 2. 删除用户令牌缓存
        String tokenKey = TOKEN_PRE + token;
        Long userId = getUserIdByAuthorization(token);
        stringRedisTemplate.delete(tokenKey);
    }

    private static class TokenInfo{
        Long userId;
        String username;
        TokenInfo(Long userId ,String username){
            this.userId = userId;
            this.username = username;
        }
    }



    /**
     * 设置值
     *
     * @param key
     * @param value
     * @return
     */
    public boolean set(String key, String value) {
        try {
            stringRedisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("RedisUtil error, set({}, {})", key, value, e);
            return false;
        }
    }

    /**
     * 设置值（设置过期时间）
     *
     * @param key
     * @param value
     * @param time   单位：秒
     * @return
     */
    public boolean set(String key, String value, Long time) {
        try {
            stringRedisTemplate.opsForValue().set(key, value, time, TimeUnit.SECONDS);
            return true;
        } catch (Exception e) {
            log.error("RedisUtil error, set({}, {}, {})", key, value, time, e);
            return false;
        }
    }

    /**
     * 获取值
     *
     * @param key
     * @return
     */
    public String get(String key) {
        try {
            return StringUtils.hasText(key)
                    ? stringRedisTemplate.opsForValue().get(key)
                    : null;
        } catch (Exception e) {
            log.error("RedisUtil error, get({})", key, e);
            return null;
        }
    }

    /**
     * 删除值
     *
     * @param key
     * @return
     */
    public boolean del(String... key) {
        try {
            if (null != key && key.length > 0) {
                if (key.length == 1) {
                    stringRedisTemplate.delete(key[0]);
                } else {
                    stringRedisTemplate.delete(
                            (Collection<String>) CollectionUtils.arrayToList(key)
                    );
                }
            }
            return true;
        } catch (Exception e) {
            log.error("RedisUtil error, del({})", key, e);
            return false;
        }
    }

    /**
     * 判断key是否存在
     *
     * @param key
     * @return
     */
    public boolean hasKey(String key) {
        try {
            return StringUtils.hasText(key)
                    ? stringRedisTemplate.hasKey(key)
                    : false;
        } catch (Exception e) {
            log.error("RedisUtil error, hasKey({})", key, e);
            return false;
        }

    }


}
