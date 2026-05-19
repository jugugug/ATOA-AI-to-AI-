// JWT 令牌提供者：负责生成、解析和验证 JWT 访问令牌和刷新令牌，是认证体系的核心组件
package org.example.atoa.security;

// 导入 JWT 声明（Claims）接口，包含令牌中的所有自定义和标准声明
import io.jsonwebtoken.Claims;
// 导入 JWT 过期异常，用于区分令牌过期和其他无效情况
import io.jsonwebtoken.ExpiredJwtException;
// 导入 JWT 工具类，提供令牌的构建和解析方法
import io.jsonwebtoken.Jwts;
// 导入密钥工具类，用于从字节数组创建 HMAC 签名密钥
import io.jsonwebtoken.security.Keys;
// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 JWT 配置类，包含密钥和过期时间等配置项
import org.example.atoa.config.JwtConfig;
// 导入用户角色枚举，用于在令牌中嵌入角色信息
import org.example.atoa.model.enums.UserRole;
// 导入 Spring 的组件注解，将该类注册为 Spring Bean
import org.springframework.stereotype.Component;

// 导入密钥接口，用于 JWT 签名验证
import javax.crypto.SecretKey;
// 导入标准字符集，确保密钥字节数组的编码一致性
import java.nio.charset.StandardCharsets;
// 导入日期类，用于设置令牌的签发时间和过期时间
import java.util.Date;

// 注册为 Spring 组件，由容器管理生命周期
@Component
// 自动生成包含 final 字段（jwtConfig）的构造函数，实现依赖注入
@RequiredArgsConstructor
// JWT 令牌提供者类，封装令牌的生成、解析和验证逻辑
public class JwtTokenProvider {

    // 注入 JWT 配置对象，包含密钥和过期时间等参数
    private final JwtConfig jwtConfig;

    // 获取签名密钥，将配置中的密钥字符串转换为 HMAC-SHA 密钥对象
    private SecretKey getSigningKey() {
        // 将密钥字符串按 UTF-8 编码转换为字节数组
        byte[] keyBytes = jwtConfig.getSecret().getBytes(StandardCharsets.UTF_8);
        // 使用 Keys 工具类从字节数组创建 HMAC-SHA 签名密钥
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // 生成访问令牌，包含用户ID、用户名和角色信息
    public String generateAccessToken(Long userId, String username, UserRole role) {
        // 获取当前时间作为令牌签发时间
        Date now = new Date();
        // 计算过期时间 = 当前时间 + 配置的访问令牌有效期（毫秒）
        Date expiryDate = new Date(now.getTime() + jwtConfig.getAccessTokenExpiration());

        // 构建 JWT 令牌并返回紧凑格式的字符串
        return Jwts.builder()
                // 设置主题（subject）为用户 ID 的字符串形式，用于后续解析时获取用户标识
                .subject(String.valueOf(userId))
                // 添加自定义声明：用户名，用于避免每次请求都查数据库
                .claim("username", username)
                // 添加自定义声明：角色名称，用于权限校验
                .claim("role", role.name())
                // 设置令牌签发时间（iat 标准声明）
                .issuedAt(now)
                // 设置令牌过期时间（exp 标准声明）
                .expiration(expiryDate)
                // 使用 HMAC 密钥对令牌进行签名，确保令牌不可篡改
                .signWith(getSigningKey())
                // 将构建器内容序列化为紧凑的 JWT 字符串（header.payload.signature）
                .compact();
    }

    // 生成刷新令牌，仅包含用户ID和类型标记，有效期较长
    public String generateRefreshToken(Long userId) {
        // 获取当前时间作为令牌签发时间
        Date now = new Date();
        // 计算过期时间 = 当前时间 + 配置的刷新令牌有效期（毫秒）
        Date expiryDate = new Date(now.getTime() + jwtConfig.getRefreshTokenExpiration());

        // 构建刷新令牌并返回紧凑格式的字符串
        return Jwts.builder()
                // 设置主题为用户 ID
                .subject(String.valueOf(userId))
                // 添加自定义声明：类型标记为 "refresh"，用于区分访问令牌和刷新令牌
                .claim("type", "refresh")
                // 设置签发时间
                .issuedAt(now)
                // 设置过期时间
                .expiration(expiryDate)
                // 使用相同的密钥签名
                .signWith(getSigningKey())
                // 序列化为 JWT 字符串
                .compact();
    }

    // 解析 JWT 令牌，返回令牌中的所有声明信息
    public Claims parseToken(String token) {
        // 创建 JWT 解析器，设置签名验证密钥
        return Jwts.parser()
                // 指定用于验证签名的密钥
                .verifyWith(getSigningKey())
                // 构建解析器实例
                .build()
                // 解析并验证令牌的签名和结构，返回已签名的声明对象
                .parseSignedClaims(token)
                // 获取令牌的载荷（Payload）中的所有声明
                .getPayload();
    }

    // 从令牌中提取用户 ID
    public Long getUserIdFromToken(String token) {
        // 解析令牌获取声明集合
        Claims claims = parseToken(token);
        // 从声明的 subject 字段解析出用户 ID 并转换为 Long 类型
        return Long.parseLong(claims.getSubject());
    }

    // 验证令牌是否有效（签名正确且未过期）
    public boolean validateToken(String token) {
        try {
            // 尝试解析令牌，解析成功即表示签名正确且未过期
            parseToken(token);
            // 令牌有效，返回 true
            return true;
        } catch (ExpiredJwtException e) {
            // 令牌已过期，返回 false（不抛异常，由调用方决定处理方式）
            return false;
        } catch (Exception e) {
            // 其他异常（签名无效、格式错误等），返回 false
            return false;
        }
    }

    // 检查令牌是否已过期
    public boolean isTokenExpired(String token) {
        try {
            // 解析令牌获取声明集合
            Claims claims = parseToken(token);
            // 比较令牌的过期时间是否早于当前时间，早于则已过期
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            // 解析时已抛出过期异常，说明令牌确实已过期
            return true;
        }
    }
}
