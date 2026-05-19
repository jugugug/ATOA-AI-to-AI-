// 职位响应 DTO：封装返回给前端的职位信息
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
// 职位响应 DTO 类，包含职位的完整信息供前端展示
public class JobPostingResponse {

    // 职位 ID，唯一标识
    private Long id;
    // 发布者用户 ID
    private Long userId;
    // 职位标题
    private String title;
    // 公司名称
    private String companyName;
    // 公司规模（如：50-200人）
    private String companySize;
    // 工作地点
    private String location;
    // 薪资范围（如：15K-25K）
    private String salaryRange;
    // 学历要求
    private String educationRequired;
    // 经验要求
    private String experienceRequired;
    // 技能要求（JSON 格式的技能列表）
    private String skillsRequired;
    // 职位描述
    private String jobDescription;
    // 加分项
    private String bonusPoints;
    // 职位状态（OPEN/CLOSED/PAUSED）
    private String status;
    // 是否启用 AI 代理
    private Boolean isAiEnabled;
    // 创建时间
    private LocalDateTime createdAt;
    // 更新时间
    private LocalDateTime updatedAt;
}
