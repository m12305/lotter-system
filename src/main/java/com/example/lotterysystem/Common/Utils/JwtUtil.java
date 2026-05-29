package com.example.lotterysystem.Common.Utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    @Autowired
    private RedisUtil redisService;

    @Value("72000")
    private Long expireTime;

    /**
     * 签名秘钥对象
     */
    private SecretKey key;

    /**
     * HS256秘钥
     */
    @Value("changeit-change-it-change-it-change-it-change-it")
    private String secret;

    /**
     * 初始化秘钥对象
     */
    @PostConstruct
    public void init() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成JWT令牌并写入缓存
     * @param userId 用户ID
     * @param username 用户名或邮箱
     * @return 令牌
     */
    public String createToken(Long userId, String username) {
        Date now = new Date();

        Date expiry = new Date(now.getTime() + expireTime);

        String token = Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", username)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();

        // token存到redis
        redisService.storeToken(token, userId, username, expireTime);

        return token;
    }


    /**
     * 获取用户ID
     * @param authorization 前端传递的令牌
     * @return 用户ID
     */
    public Long getUserIdByAuthorization(String authorization) {
        // 1. 从redis中去获取ID
        return redisService.getUserIdByAuthorization(authorization);
    }

    /**
     * 删除令牌
     * @param authorization 用户令牌
     */
    public void removeAuthorization(String authorization) {
        redisService.removeAuthorization(authorization);
    }
}
