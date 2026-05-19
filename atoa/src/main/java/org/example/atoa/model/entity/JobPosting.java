// 职位实体类：映射数据库 job_posting 表，与 User 多对一关联，包含 AI 匹配相关字段
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
// 导入职位状态枚举
import org.example.atoa.model.enums.JobStatus;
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
// 指定映射的数据库表名为 "job_posting"
@Table(name = "job_posting")
public class JobPosting {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 与 User 的多对一关联，懒加载，user_id 列不允许为空
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 职位名称，不允许为空，最大长度 100
    @Column(nullable = false, length = 100)
    private String title;

    // 公司名称，映射到数据库列 company_name，最大长度 100
    @Column(name = "company_name", length = 100)
    private String companyName;

    // 公司规模，映射到数据库列 company_size，最大长度 30
    @Column(name = "company_size", length = 30)
    private String companySize;

    // 工作地点，最大长度 50
    @Column(length = 50)
    private String location;

    // 薪资范围，映射到数据库列 salary_range，最大长度 30
    @Column(name = "salary_range", length = 30)
    private String salaryRange;

    // 学历要求，映射到数据库列 education_required，最大长度 20
    @Column(name = "education_required", length = 20)
    private String educationRequired;

    // 经验要求，映射到数据库列 experience_required，最大长度 30
    @Column(name = "experience_required", length = 30)
    private String experienceRequired;

    // 技能要求，映射到数据库列 skills_required，使用 TEXT 类型
    @Column(name = "skills_required", columnDefinition = "TEXT")
    private String skillsRequired;

    // 职位描述，映射到数据库列 job_description，使用 TEXT 类型
    @Column(name = "job_description", columnDefinition = "TEXT")
    private String jobDescription;

    // 加分项，映射到数据库列 bonus_points，使用 TEXT 类型
    @Column(name = "bonus_points", columnDefinition = "TEXT")
    private String bonusPoints;

    // 职位状态枚举，以字符串形式存储，默认为 OPEN（开放中）
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private JobStatus status = JobStatus.OPEN;

    // 是否开启 AI 匹配，默认为 false
    @Builder.Default
    @Column(name = "is_ai_enabled", nullable = false)
    private Boolean isAiEnabled = false;

    // 创建时间，由 Hibernate 自动填充，不可更新
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // 更新时间，由 Hibernate 自动填充
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
