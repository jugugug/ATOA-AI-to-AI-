// 匹配结果实体类：映射数据库 match_result 表，存储 AI 匹配的双向评分、风险分析和脱敏标记
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
// 导入匹配状态枚举
import org.example.atoa.model.enums.MatchStatus;
// 导入 Hibernate 时间戳注解
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

// 导入时间类型
import java.time.LocalDateTime;

// 自动生成 getter/setter 等方法
@Data
// 标记为 JPA 实体类
@Entity
// 启用建造者模式
@Builder
// 自动生成无参构造函数
@NoArgsConstructor
// 自动生成全参构造函数
@AllArgsConstructor
// 指定映射的数据库表名为 "match_result"
@Table(name = "match_result")
public class MatchResult {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 与 Resume 的多对一关联，懒加载，resume_id 列不允许为空
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    // 与 JobPosting 的多对一关联，懒加载，job_id 列不允许为空
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    // 求职者侧评分（0-100），映射到数据库列 seeker_score
    @Column(name = "seeker_score")
    private Integer seekerScore;

    // 求职者侧 AI 分析文本，映射到数据库列 seeker_reason
    @Column(name = "seeker_reason", columnDefinition = "TEXT")
    private String seekerReason;

    // 求职者侧风险分析文本，映射到数据库列 seeker_risk
    @Column(name = "seeker_risk", columnDefinition = "TEXT")
    private String seekerRisk;

    // 求职者是否愿意投递，映射到数据库列 seeker_will_apply
    @Column(name = "seeker_will_apply")
    private Boolean seekerWillApply;

    // 招聘方侧评分（0-100），映射到数据库列 recruiter_score
    @Column(name = "recruiter_score")
    private Integer recruiterScore;

    // 招聘方侧 AI 分析文本，映射到数据库列 recruiter_reason
    @Column(name = "recruiter_reason", columnDefinition = "TEXT")
    private String recruiterReason;

    // 招聘方侧风险分析文本，映射到数据库列 recruiter_risk
    @Column(name = "recruiter_risk", columnDefinition = "TEXT")
    private String recruiterRisk;

    // 招聘方是否初筛通过，映射到数据库列 recruiter_shortlisted
    @Column(name = "recruiter_shortlisted")
    private Boolean recruiterShortlisted;

    // 综合评分（0-100），映射到数据库列 overall_score
    @Column(name = "overall_score")
    private Integer overallScore;

    // 匹配状态枚举，以字符串形式存储，默认为 PENDING（待处理）
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private MatchStatus status = MatchStatus.PENDING;

    // 推荐建议文本
    @Column(columnDefinition = "TEXT")
    private String recommendation;

    // 匹配报告全文
    @Column(columnDefinition = "TEXT")
    private String report;

    // 是否脱敏，默认为 true（初筛通过后解锁真实信息），映射到数据库列 is_desensitized
    @Builder.Default
    @Column(name = "is_desensitized", nullable = false)
    private Boolean isDesensitized = true;

    // 创建时间，由 Hibernate 自动填充，不可更新
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // 更新时间，由 Hibernate 自动填充
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
