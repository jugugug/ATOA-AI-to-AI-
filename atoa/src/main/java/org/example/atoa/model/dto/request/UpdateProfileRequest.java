// 更新用户资料请求 DTO：封装用户修改个人信息时提交的字段，所有字段均为可选
package org.example.atoa.model.dto.request;

// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 更新用户资料请求 DTO 类，所有字段可选，仅更新前端提交的非 null 字段
public class UpdateProfileRequest {

    // 邮箱字段，可选更新，需在业务层校验格式和唯一性
    private String email;

    // 手机号字段，可选更新，需在业务层校验格式和唯一性
    private String phone;

    // 头像 URL 字段，可选更新，指向用户上传的头像文件地址
    private String avatar;
}
