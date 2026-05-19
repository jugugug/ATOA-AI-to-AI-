// 简历响应 DTO：封装返回给前端的简历信息，支持脱敏控制
package org.example.atoa.model.dto.response;

// 导入 Lombok 全参构造函数注解
import lombok.AllArgsConstructor;
// 导入 Lombok 建造者模式注解
import lombok.Builder;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;
// 导入 Lombok 无参构造函数注解
import lombok.NoArgsConstructor;

// 导入时间类型，用于返回创建和更新时间
import java.time.LocalDateTime;

// 自动生成 getter/setter 等方法
@Data
// 启用建造者模式创建对象
@Builder
// 自动生成无参构造函数
@NoArgsConstructor
// 自动生成全参构造函数
@AllArgsConstructor
// 简历响应 DTO 类，根据脱敏标记决定是否返回真实姓名等敏感信息
public class ResumeResponse {

    // 简历 ID，唯一标识
    private Long id;
    // 所属用户 ID
    private Long userId;
    // 姓名（脱敏时显示为 "张**" 等掩码格式）
    private String name;
    // 手机号（脱敏时显示为 "138****1234" 等掩码格式）
    private String phone;
    // 邮箱（脱敏时显示为 "a***@example.com" 等掩码格式）
    private String email;
    // 年龄
    private Integer age;
    // 学历（如：本科、硕士）
    private String education;
    // 毕业院校
    private String university;
    // 工作年限
    private Integer yearsOfExperience;
    // 技能栈（JSON 格式的技能列表）
    private String skills;
    // 工作经验（JSON 格式的工作经历详情）
    private String experience;
    // 期望薪资（如：15K-25K）
    private String expectedSalary;
    // 期望职位
    private String expectedPosition;
    // 自我总结
    private String selfSummary;
    // 简历附件 URL
    private String attachmentUrl;
    // AI 生成的简历摘要
    private String aiSummary;
    // 是否启用 AI 代理
    private Boolean isAiEnabled;
    // 创建时间
    private LocalDateTime createdAt;
    // 更新时间
    private LocalDateTime updatedAt;
}
