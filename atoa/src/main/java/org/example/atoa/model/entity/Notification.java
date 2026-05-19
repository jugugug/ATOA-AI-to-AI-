// 通知实体类：映射数据库 notification 表，存储系统通知和匹配结果通知
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
// 导入通知类型枚举
import org.example.atoa.model.enums.NotificationType;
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
// 指定映射的数据库表名为 "notification"
@Table(name = "notification")
public class Notification {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 与 User 的多对一关联，懒加载，user_id 列不允许为空
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 通知类型枚举，以字符串形式存储，不允许为空
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    // 通知标题，不允许为空，最大长度 200
    @Column(nullable = false, length = 200)
    private String title;

    // 通知内容，使用 TEXT 类型存储
    @Column(columnDefinition = "TEXT")
    private String content;

    // 是否已读，默认为 false，映射到数据库列 is_read
    @Builder.Default
    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    // 跳转链接，最大长度 500
    @Column(length = 500)
    private String link;

    // 创建时间，由 Hibernate 自动填充，不可更新
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
