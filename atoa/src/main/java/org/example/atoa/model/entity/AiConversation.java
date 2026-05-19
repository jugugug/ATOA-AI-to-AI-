// AI 对话记录实体类：映射数据库 ai_conversation 表，存储 AI 匹配过程中的多轮对话
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
// 导入 Hibernate 创建时间戳注解
import org.hibernate.annotations.CreationTimestamp;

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
// 指定映射的数据库表名为 "ai_conversation"
@Table(name = "ai_conversation")
public class AiConversation {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 与 MatchResult 的多对一关联，懒加载，match_id 列不允许为空
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private MatchResult matchResult;

    // 对话轮次编号，不允许为空
    @Column(nullable = false)
    private Integer round;

    // 发言方标识（如 SEEKER_AGENT / RECRUITER_AGENT / SYSTEM），不允许为空
    @Column(nullable = false, length = 20)
    private String speaker;

    // 对话内容，不允许为空，使用 TEXT 类型存储
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // 创建时间，由 Hibernate 自动填充，不可更新
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
