// 更新职位请求 DTO：封装招聘方修改职位时提交的字段，所有字段均为可选
package org.example.atoa.model.dto.request;

// 导入长度校验注解，限制字符串字段的最大长度
import jakarta.validation.constraints.Size;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;

// 自动生成 getter/setter 等方法
@Data
// 更新职位请求 DTO 类，所有字段可选，仅更新前端提交的非 null 字段
public class JobPostingUpdateRequest {

    // 职位标题字段，可选更新，最大长度 100 个字符
    @Size(max = 100, message = "职位标题长度不能超过100")
    private String title;

    // 公司名称字段，可选更新，最大长度 100 个字符
    @Size(max = 100, message = "公司名称长度不能超过100")
    private String companyName;

    // 公司规模字段，可选更新，最大长度 30 个字符
    @Size(max = 30, message = "公司规模长度不能超过30")
    private String companySize;

    // 工作地点字段，可选更新，最大长度 50 个字符
    @Size(max = 50, message = "工作地点长度不能超过50")
    private String location;

    // 薪资范围字段，可选更新，最大长度 30 个字符
    @Size(max = 30, message = "薪资范围长度不能超过30")
    private String salaryRange;

    // 学历要求字段，可选更新，最大长度 20 个字符
    @Size(max = 20, message = "学历要求长度不能超过20")
    private String educationRequired;

    // 经验要求字段，可选更新，最大长度 30 个字符
    @Size(max = 30, message = "经验要求长度不能超过30")
    private String experienceRequired;

    // 技能要求字段，可选更新，存储 JSON 格式的技能列表
    private String skillsRequired;

    // 职位描述字段，可选更新，存储职位的详细描述文本
    private String jobDescription;

    // 加分项字段，可选更新，存储职位的加分条件文本
    private String bonusPoints;

    // 职位状态字段，可选更新，值为 OPEN/CLOSED/PAUSED 之一
    private String status;

    // 是否启用 AI 代理字段，可选更新，启用后 AI 可代替招聘方参与匹配对话
    private Boolean isAiEnabled;
}
