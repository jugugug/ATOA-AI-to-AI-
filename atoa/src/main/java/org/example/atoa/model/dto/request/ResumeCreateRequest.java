// 创建简历请求 DTO：封装求职者创建简历时提交的信息，包含字段校验注解
package org.example.atoa.model.dto.request;

// 导入最大值校验注解，限制数值字段的上限
import jakarta.validation.constraints.Max;
// 导入最小值校验注解，限制数值字段的下限
import jakarta.validation.constraints.Min;
// 导入长度校验注解，限制字符串字段的最大长度
import jakarta.validation.constraints.Size;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 创建简历请求 DTO 类，用于接收求职者提交的简历创建表单数据
public class ResumeCreateRequest {

    // 姓名字段，最大长度 50 个字符
    @Size(max = 50, message = "姓名长度不能超过50")
    private String name;

    // 手机号字段，最大长度 20 个字符
    @Size(max = 20, message = "手机号长度不能超过20")
    private String phone;

    // 邮箱字段，最大长度 100 个字符
    @Size(max = 100, message = "邮箱长度不能超过100")
    private String email;

    // 年龄字段，最小值 16 岁，最大值 100 岁
    @Min(value = 16, message = "年龄不能小于16")
    @Max(value = 100, message = "年龄不能大于100")
    private Integer age;

    // 学历字段，最大长度 20 个字符（如：本科、硕士、博士）
    @Size(max = 20, message = "学历长度不能超过20")
    private String education;

    // 院校字段，最大长度 100 个字符
    @Size(max = 100, message = "院校长度不能超过100")
    private String university;

    // 工作年限字段，最小值 0（应届生）
    @Min(0)
    private Integer yearsOfExperience;

    // 技能栈字段，存储 JSON 格式的技能列表（如：["Java","Spring Boot","MySQL"]）
    private String skills;

    // 工作经验字段，存储 JSON 格式的工作经历详情
    private String experience;

    // 期望薪资字段，最大长度 30 个字符（如：15K-25K）
    @Size(max = 30, message = "期望薪资长度不能超过30")
    private String expectedSalary;

    // 期望职位字段，最大长度 50 个字符
    @Size(max = 50, message = "期望职位长度不能超过50")
    private String expectedPosition;

    // 自我总结字段，存储求职者的自我评价文本
    private String selfSummary;

    // 简历附件 URL 字段，最大长度 500 个字符，指向上传的简历文件
    @Size(max = 500, message = "附件URL长度不能超过500")
    private String attachmentUrl;

    // 是否启用 AI 代理字段，默认为 false，启用后 AI 可代替求职者参与匹配对话
    private Boolean isAiEnabled = false;
}
