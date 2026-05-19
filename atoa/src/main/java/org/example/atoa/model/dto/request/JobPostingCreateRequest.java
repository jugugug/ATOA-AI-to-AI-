// 创建职位请求 DTO：封装招聘方发布职位时提交的信息，包含必填和选填字段校验
package org.example.atoa.model.dto.request;

// 导入非空校验注解，确保字段值不为 null、空字符串或纯空白
import jakarta.validation.constraints.NotBlank;
// 导入长度校验注解，限制字符串字段的最大长度
import jakarta.validation.constraints.Size;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 创建职位请求 DTO 类，用于接收招聘方提交的职位发布表单数据
public class JobPostingCreateRequest {

    // 职位标题字段，不允许为空，最大长度 100 个字符
    @NotBlank(message = "职位标题不能为空")
    @Size(max = 100, message = "职位标题长度不能超过100")
    private String title;

    // 公司名称字段，最大长度 100 个字符
    @Size(max = 100, message = "公司名称长度不能超过100")
    private String companyName;

    // 公司规模字段，最大长度 30 个字符（如：50-200人、500人以上）
    @Size(max = 30, message = "公司规模长度不能超过30")
    private String companySize;

    // 工作地点字段，最大长度 50 个字符（如：北京市海淀区）
    @Size(max = 50, message = "工作地点长度不能超过50")
    private String location;

    // 薪资范围字段，最大长度 30 个字符（如：15K-25K）
    @Size(max = 30, message = "薪资范围长度不能超过30")
    private String salaryRange;

    // 学历要求字段，最大长度 20 个字符（如：本科及以上）
    @Size(max = 20, message = "学历要求长度不能超过20")
    private String educationRequired;

    // 经验要求字段，最大长度 30 个字符（如：3-5年）
    @Size(max = 30, message = "经验要求长度不能超过30")
    private String experienceRequired;

    // 技能要求字段，存储 JSON 格式的技能列表（如：["Java","Spring Boot","MySQL"]）
    private String skillsRequired;

    // 职位描述字段，存储职位的详细描述文本
    private String jobDescription;

    // 加分项字段，存储职位的加分条件文本
    private String bonusPoints;

    // 是否启用 AI 代理字段，默认为 false，启用后 AI 可代替招聘方参与匹配对话
    private Boolean isAiEnabled = false;
}
