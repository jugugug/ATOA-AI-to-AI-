// 通知服务：管理系统通知的创建、查询、已读标记等业务逻辑
// 该服务负责通知的完整生命周期管理，包括：
// 1. 创建并发送通知（匹配结果、系统消息等）
// 2. 查询用户的通知列表
// 3. 标记单条/全部通知为已读
// 4. 统计用户未读通知数量
package org.example.atoa.service;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入通知响应 DTO
import org.example.atoa.model.dto.response.NotificationResponse;
// 导入通知实体类，映射数据库中的通知表
import org.example.atoa.model.entity.Notification;
// 导入通知类型枚举，定义 MATCH_RESULT（匹配结果）和 SYSTEM（系统消息）两种类型
import org.example.atoa.model.enums.NotificationType;
// 导入通知数据访问接口，提供通知表的数据库操作
import org.example.atoa.model.entity.User;
import org.example.atoa.repository.NotificationRepository;
import org.example.atoa.repository.UserRepository;
// 导入 SSE 管理器，用于实时推送通知
import org.example.atoa.sse.SseManager;
// 导入 Spring 的 Service 注解，标记该类为业务服务组件
import org.springframework.stereotype.Service;
// 导入 Spring 的事务注解，标记方法需要在事务中执行
import org.springframework.transaction.annotation.Transactional;

// 导入 List 集合类，用于返回通知列表
import java.util.List;
// 导入 Spring Data 的 Page 分页接口，用于返回分页结果
import org.springframework.data.domain.Page;
// 导入 Spring Data 的 PageRequest 分页请求类，用于构建分页参数
import org.springframework.data.domain.PageRequest;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 通知服务类：管理系统通知的创建、查询、已读标记等业务逻辑
public class NotificationService {

    // 通知数据访问接口，通过构造函数注入，提供通知表的数据库操作
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SseManager sseManager;

    // 发送通知方法
    // 创建通知记录并保存到数据库，同时通过 SSE 实时推送给用户
    // @param userId 接收通知的用户ID
    // @param type 通知类型（MATCH_RESULT 或 SYSTEM）
    // @param title 通知标题
    // @param content 通知内容
    // @param link 通知关联的链接，点击后跳转的页面路径
    // @return Notification 保存后的通知实体（包含自增ID）
    @Transactional
    public Notification sendNotification(Long userId, NotificationType type,
                                          String title, String content, String link) {
        Notification notification = Notification.builder()
                .user(userRepository.getReferenceById(userId))
                .type(type)
                .title(title)
                .content(content)
                .link(link)
                .isRead(false)
                .build();

        // 将通知实体保存到数据库，返回包含自增ID的持久化对象
        notification = notificationRepository.save(notification);
        // 记录通知发送成功的日志，包含通知ID和用户ID
        log.info("Notification sent: id={}, userId={}", notification.getId(), userId);

        // 通过 SSE 实时推送通知给用户，确保用户能即时收到通知
        sseManager.sendEvent(userId, "notification", title,
                // 推送数据包含通知ID、标题和内容
                java.util.Map.of("id", notification.getId(), "title", title, "content", content));

        // 返回保存后的通知实体
        return notification;
    }

    // 查询用户通知列表方法
    // 根据用户ID查询所有通知，按创建时间降序排列（最新通知在前）
    // @param userId 用户ID
    // @return List<NotificationResponse> 通知响应 DTO 列表
    public List<NotificationResponse> getUserNotifications(Long userId) {
        // 根据用户ID查询所有通知，将每个通知实体转换为响应 DTO，收集为列表返回
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    // 分页查询用户通知列表方法
    // 根据用户ID分页查询通知，按创建时间降序排列（最新通知在前）
    // @param userId 用户ID
    // @param page 页码，从0开始
    // @param size 每页大小
    // @return Page<NotificationResponse> 分页通知响应 DTO
    public Page<NotificationResponse> getNotifications(Long userId, int page, int size) {
        // 构建分页请求参数，按创建时间降序排列
        PageRequest pageRequest = PageRequest.of(page, size);
        // 根据用户ID分页查询通知，将每个通知实体转换为响应 DTO
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(userId, pageRequest)
                .map(this::toResponse);
    }

    // 标记单条通知为已读方法
    // 验证通知归属权限，将指定通知标记为已读状态
    // @param notificationId 通知ID
    // @param userId 用户ID，用于验证操作权限
    // @throws BusinessException 如果通知不存在或无权操作
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        // 根据通知ID查询通知，如果不存在则抛出业务异常
        Notification notification = notificationRepository.findById(notificationId)
                // 通知不存在时抛出业务异常
                .orElseThrow(() -> new org.example.atoa.common.BusinessException("通知不存在"));

        // 验证当前用户是否为通知的接收者，如果不是则抛出权限异常
        if (!notification.getUser().getId().equals(userId)) {
            // 非通知接收者，抛出业务异常
            throw new org.example.atoa.common.BusinessException("无权操作此通知");
        }

        // 将通知标记为已读
        notification.setIsRead(true);
        // 保存更新后的通知实体
        notificationRepository.save(notification);
    }

    // 标记全部通知为已读方法
    // 将指定用户的所有未读通知一次性标记为已读状态
    // @param userId 用户ID
    @Transactional
    public void markAllAsRead(Long userId) {
        // 调用自定义的批量更新方法，将所有未读通知标记为已读
        notificationRepository.markAllAsReadByUserId(userId);
    }

    // 统计未读通知数量方法
    // @param userId 用户ID
    // @return long 未读通知数量
    public long getUnreadCount(Long userId) {
        // 调用自定义的计数方法，统计指定用户的未读通知数量
        return notificationRepository.countByUser_IdAndIsReadFalse(userId);
    }

    // 将通知实体转换为响应 DTO 的私有方法
    // 提取通知的关键信息，构建用于返回给前端的通知响应对象
    // @param notification 通知实体对象
    // @return NotificationResponse 通知响应 DTO
    private NotificationResponse toResponse(Notification notification) {
        // 使用 Builder 模式构建通知响应 DTO
        return NotificationResponse.builder()
                // 设置通知ID
                .id(notification.getId())
                // 设置通知类型（枚举转字符串）
                .type(notification.getType().name())
                // 设置通知标题
                .title(notification.getTitle())
                // 设置通知内容
                .content(notification.getContent())
                // 设置通知关联链接
                .link(notification.getLink())
                // 设置已读状态
                .isRead(notification.getIsRead())
                // 设置创建时间
                .createdAt(notification.getCreatedAt())
                // 完成构建
                .build();
    }
}
