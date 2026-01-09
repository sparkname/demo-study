package com.lin.userservice.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 密码加密工具类
 * 使用 BCrypt 算法进行密码加密和验证
 */
@Component
public class PasswordUtil {

    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 加密密码
     * @param rawPassword 原始密码
     * @return 加密后的密码
     */
    public String encode(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /**
     * 验证密码
     * @param rawPassword 原始密码
     * @param encodedPassword 加密后的密码
     * @return 是否匹配
     */
    public boolean matches(String rawPassword, String encodedPassword) {
        // 兼容旧的明文密码（迁移期间）
        if (encodedPassword != null && !encodedPassword.startsWith("$2a$") && !encodedPassword.startsWith("$2b$")) {
            // 如果存储的密码不是 BCrypt 格式，则使用明文比较（仅用于迁移期）
            return rawPassword.equals(encodedPassword);
        }
        return encoder.matches(rawPassword, encodedPassword);
    }

    /**
     * 判断密码是否已经加密
     * @param password 密码
     * @return 是否已加密
     */
    public boolean isEncrypted(String password) {
        return password != null && (password.startsWith("$2a$") || password.startsWith("$2b$"));
    }
}
