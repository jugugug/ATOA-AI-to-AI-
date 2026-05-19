// 通知响应 DTO：封装返回给前端的通知信息，用于消息列表展示
package org.example.atoa.model.dto.response;

// 导入 Lombok 全参构造函数注解
import lombok.AllArgsConstructor;
// 导入 Lombok 建造者模式注解
import lombok.Builder;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;
// 导入 Lombok 无参构造函数注解
import lombok.NoArgsConstructor;

// 导入时间类型，用于返回通知创建时间
import java.time.LocalDateTime;

// 自动生成 getter/setter 等方法
@Data
// 启用建造者模式创建对象
@Builder
// 自动生成无参构造函数
@NoArgsConstructor
// 自动生成全参构造函数
@AllArgsConstructor
// 通知响应 DTO 类，前端根据 type 字段渲染不同样式的通知卡片
public class NotificationResponse {

    // 通知 ID，唯一标识
    private Long id;
    // 通知类型（MATCH_RESULT/MATCH_SUCCESS/NEW_RECOMMENDATION/INTERVIEW_INVITE/AI_STATUS/SYSTEM）
    private String type;
    // 通知标题
    private String title;
    // 通知内容正文
    private String content;
    // 是否已读，false 表示未读，前端据此显示红点提示
    private Boolean isRead;
    // 关联链接，点击通知后跳转的目标页面路径
    private String link;
    // 通知创建时间
    private LocalDateTime createdAt;
}
