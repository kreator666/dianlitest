package com.dianli.dc.service;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 服务：内存存储，value 为过期时间（24 小时）
 */
@Service
public class TokenService {

    /** token -> 过期时间 */
    private final Map<String, LocalDateTime> tokenStore = new ConcurrentHashMap<>();

    /** token 有效期：24 小时 */
    private static final long EXPIRE_HOURS = 24;

    /**
     * 创建并存储 token
     *
     * @return token 字符串
     */
    public String createToken() {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, LocalDateTime.now().plusHours(EXPIRE_HOURS));
        return token;
    }

    /**
     * 校验 token 是否存在且未过期
     *
     * @param token token 字符串
     * @return true 有效
     */
    public boolean validate(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        LocalDateTime expireAt = tokenStore.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt.isBefore(LocalDateTime.now())) {
            // 过期则清理
            tokenStore.remove(token);
            return false;
        }
        return true;
    }

    /**
     * 移除 token（登出时使用）
     *
     * @param token token 字符串
     */
    public void remove(String token) {
        tokenStore.remove(token);
    }
}
