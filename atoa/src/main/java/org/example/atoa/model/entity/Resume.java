// 简历实体类：映射数据库 resume 表，与 User 一对一关联，包含 AI 匹配相关字段
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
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
// 指定映射的数据库表名为 "resume"
@Table(name = "resume")
public class Resume {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 与 User 的一对一关联，懒加载，user_id 列唯一且不允许为空
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    // 姓名字段，最大长度 50
    @Column(length = 50)
    private String name;

    // 手机号字段，最大长度 20
    @Column(length = 20)
    private String phone;

    // 邮箱字段，最大长度 100
    @Column(length = 100)
    private String email;

    // 年龄字段
    private Integer age;

    // 学历字段，最大长度 20
    @Column(length = 20)
    private String education;

    // 院校字段，最大长度 100
    @Column(length = 100)
    private String university;

    // 工作年限字段，映射到数据库列 years_of_experience
    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    // 技能列表，使用 TEXT 类型存储（可存储较长文本）
    @Column(columnDefinition = "TEXT")
    private String skills;

    // 工作经验描述，使用 TEXT 类型存储
    @Column(columnDefinition = "TEXT")
    private String experience;

    // 期望薪资，映射到数据库列 expected_salary，最大长度 30
    @Column(name = "expected_salary", length = 30)
    private String expectedSalary;

    // 期望职位，映射到数据库列 expected_position，最大长度 50
    @Column(name = "expected_position", length = 50)
    private String expectedPosition;

    // 自我总结，映射到数据库列 self_summary，使用 TEXT 类型
    @Column(name = "self_summary", columnDefinition = "TEXT")
    private String selfSummary;

    // 附件 URL，映射到数据库列 attachment_url，最大长度 500
    @Column(name = "attachment_url", length = 500)
    private String attachmentUrl;

    // AI 生成的简历摘要，映射到数据库列 ai_summary，使用 TEXT 类型
    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    // 是否开启 AI 匹配，默认为 false，映射到数据库列 is_ai_enabled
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
