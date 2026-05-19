// 匹配结果响应 DTO：封装返回给前端的匹配结果信息，包含双向评分和脱敏标记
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
// 匹配结果响应 DTO 类，前端根据 isDesensitized 字段决定是否展示真实姓名等敏感信息
public class MatchResultResponse {

    // 匹配结果 ID，唯一标识
    private Long id;
    // 关联的简历 ID
    private Long resumeId;
    // 关联的职位 ID
    private Long jobId;
    // 简历对应的姓名（脱敏时显示掩码格式）
    private String resumeName;
    // 职位标题
    private String jobTitle;
    // 求职者侧评分（0-100）
    private Integer seekerScore;
    // 求职者侧 AI 分析文本
    private String seekerReason;
    // 求职者侧风险分析文本
    private String seekerRisk;
    // 求职者是否愿意投递
    private Boolean seekerWillApply;
    // 招聘方侧评分（0-100）
    private Integer recruiterScore;
    // 招聘方侧 AI 分析文本
    private String recruiterReason;
    // 招聘方侧风险分析文本
    private String recruiterRisk;
    // 招聘方是否初筛通过
    private Boolean recruiterShortlisted;
    // 综合评分（0-100）
    private Integer overallScore;
    // 匹配状态（PENDING/SEEKER_EVALUATED 等）
    private String status;
    // 推荐建议文本
    private String recommendation;
    // 匹配报告全文
    private String report;
    // 是否脱敏，true 表示姓名等敏感信息已脱敏，初筛通过后解锁
    private Boolean isDesensitized;
    // 创建时间
    private LocalDateTime createdAt;
    // 更新时间
    private LocalDateTime updatedAt;
}
