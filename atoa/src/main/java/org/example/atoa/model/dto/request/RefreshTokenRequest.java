// 刷新令牌请求 DTO：封装刷新访问令牌时所需的 refresh_token，用于无感续期
package org.example.atoa.model.dto.request;

// 导入非空校验注解，确保刷新令牌不为空
import jakarta.validation.constraints.NotBlank;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 刷新令牌请求 DTO 类，用于在 accessToken 过期后通过 refreshToken 获取新的令牌对
public class RefreshTokenRequest {

    // 刷新令牌字段，不允许为空，由登录/注册时签发，有效期较长（默认7天）
    @NotBlank(message = "refreshToken不能为空")
    private String refreshToken;
}
