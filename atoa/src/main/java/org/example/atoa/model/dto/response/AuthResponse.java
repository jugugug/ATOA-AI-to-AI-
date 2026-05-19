// 认证响应 DTO：封装登录/注册成功后返回的令牌对和用户基本信息
package org.example.atoa.model.dto.response;

// 导入 Lombok 全参构造函数注解
import lombok.AllArgsConstructor;
// 导入 Lombok 建造者模式注解
import lombok.Builder;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;
// 导入 Lombok 无参构造函数注解
import lombok.NoArgsConstructor;
// 导入用户角色枚举，用于标识当前用户的角色类型
import org.example.atoa.model.enums.UserRole;

// 自动生成 getter/setter 等方法
@Data
// 启用建造者模式创建对象
@Builder
// 自动生成无参构造函数
@NoArgsConstructor
// 自动生成全参构造函数
@AllArgsConstructor
// 认证响应 DTO 类，包含 JWT 令牌对和用户信息
public class AuthResponse {

    // 访问令牌，用于后续 API 请求的身份认证，有效期较短（默认2小时）
    private String accessToken;
    // 刷新令牌，用于在 accessToken 过期后获取新的令牌对，有效期较长（默认7天）
    private String refreshToken;
    // accessToken 的过期时间戳（秒），前端据此判断何时需要刷新令牌
    private Long expiresIn;
    // 用户基本信息嵌套对象
    private UserInfo user;

    // 用户基本信息内部类，封装返回给前端的用户核心字段
    @Data
    // 启用建造者模式
    @Builder
    // 自动生成无参构造函数
    @NoArgsConstructor
    // 自动生成全参构造函数
    @AllArgsConstructor
    public static class UserInfo {
        // 用户 ID，唯一标识
        private Long id;
        // 用户名
        private String username;
        // 邮箱地址
        private String email;
        // 手机号码
        private String phone;
        // 用户角色（SEEKER 或 RECRUITER）
        private UserRole role;
        // 头像 URL
        private String avatar;
    }
}
