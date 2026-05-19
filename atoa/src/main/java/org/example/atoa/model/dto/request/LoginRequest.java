// 登录请求 DTO：封装用户登录时提交的用户名和密码，包含非空校验
package org.example.atoa.model.dto.request;

// 导入非空校验注解，确保字段值不为 null、空字符串或纯空白
import jakarta.validation.constraints.NotBlank;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 登录请求 DTO 类，用于接收前端提交的登录表单数据
public class LoginRequest {

    // 用户名字段，不允许为空，登录时必须提供
    @NotBlank(message = "用户名不能为空")
    private String username;

    // 密码字段，不允许为空，登录时必须提供（前端传输明文，后端与 BCrypt 密文比对）
    @NotBlank(message = "密码不能为空")
    private String password;
}
