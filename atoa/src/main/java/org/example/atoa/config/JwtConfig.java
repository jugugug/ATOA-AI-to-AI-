// JWT 配置类：从 application.yml 中读取 JWT 令牌相关的配置参数（密钥、过期时间等）
package org.example.atoa.config;

// 导入 Lombok 的 Data 注解，自动生成 getter/setter/toString/equals/hashCode 方法
import lombok.Data;
// 导入 Spring 的配置属性绑定注解，将 yml 中 jwt 前缀下的属性映射到类字段
import org.springframework.boot.context.properties.ConfigurationProperties;
// 导入 Spring 的组件注解，将该类注册为 Spring Bean
import org.springframework.stereotype.Component;

// 使用 Data 注解自动生成所有字段的访问器和修改器方法
@Data
// 注册为 Spring 组件，由容器管理
@Component
// 绑定 application.yml 中前缀为 "jwt" 的配置项到该类的字段
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {

    // JWT 签名密钥，用于生成和验证令牌的 HMAC 签名
    private String secret;
    // 访问令牌的过期时间（毫秒），通常设置较短（如 2 小时）
    private long accessTokenExpiration;
    // 刷新令牌的过期时间（毫秒），通常设置较长（如 7 天），用于无感刷新访问令牌
    private long refreshTokenExpiration;
}
