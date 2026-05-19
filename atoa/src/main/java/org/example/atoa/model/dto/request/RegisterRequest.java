// 注册请求 DTO：封装用户注册时提交的所有必填信息，包含 JSR-303 校验注解确保数据合法性
package org.example.atoa.model.dto.request;

// 导入非空校验注解，确保字段值不为 null、空字符串或纯空白
import jakarta.validation.constraints.NotBlank;
// 导入正则表达式校验注解，用于验证邮箱和手机号格式
import jakarta.validation.constraints.Pattern;
// 导入长度校验注解，限制字符串字段的最小和最大长度
import jakarta.validation.constraints.Size;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;
// 导入用户角色枚举（本类中未直接使用，但保留供扩展参考）
import org.example.atoa.model.enums.UserRole;

// 自动生成 getter/setter 等方法
@Data
// 注册请求 DTO 类，用于接收前端提交的注册表单数据
public class RegisterRequest {

    // 用户名字段，不允许为空，长度限制 3-50 个字符
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度3-50")
    private String username;

    // 密码字段，不允许为空，长度限制 6-100 个字符（前端传输明文，后端加密存储）
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码长度6-100")
    private String password;

    // 邮箱字段，可选填写，正则校验格式：空字符串或标准邮箱格式
    @Pattern(regexp = "^$|^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$", message = "邮箱格式不正确")
    private String email;

    // 手机号字段，可选填写，正则校验格式：空字符串或中国大陆手机号（1开头，第二位3-9，共11位）
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    // 角色字段，不允许为空，正则限制只能为 SEEKER（求职者）或 RECRUITER（招聘方）
    @NotBlank(message = "请选择角色")
    @Pattern(regexp = "SEEKER|RECRUITER", message = "角色只能为SEEKER或RECRUITER")
    private String role;
}
