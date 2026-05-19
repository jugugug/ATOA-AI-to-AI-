// 通知控制器：提供通知查询、已读标记等 REST API 端点
// 该控制器负责处理所有与通知管理相关的 HTTP 请求
// 包括分页查询通知列表、获取未读通知数量、标记单条通知已读、标记全部通知已读等功能
package org.example.atoa.controller;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类 Result，用于包装所有 API 的返回结果
import org.example.atoa.common.Result;
// 导入通知响应 DTO，包含通知的类型、标题、内容、已读状态等信息
import org.example.atoa.model.dto.response.NotificationResponse;
// 导入通知服务，处理通知的查询、已读标记等业务逻辑
import org.example.atoa.service.NotificationService;
// 导入 Spring Data 的 Page 分页接口，用于返回分页结果
import org.springframework.data.domain.Page;
// 导入 Spring Security 的 Authentication 接口，表示当前认证用户的信息
import org.springframework.security.core.Authentication;
// 导入 Spring Web 的注解，包括 RequestMapping、GetMapping、PutMapping 等
import org.springframework.web.bind.annotation.*;

// 使用 RestController 注解标记该类为 REST 控制器
@RestController
// 使用 RequestMapping 注解定义该控制器的基础路径为 /notification
@RequestMapping("/notification")
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 通知控制器类：处理通知的查询和已读标记等请求
public class NotificationController {

    // 通知服务实例，通过构造函数注入，处理通知相关的业务逻辑
    private final NotificationService notificationService;

    // 分页查询通知列表接口
    // 获取当前用户的通知列表，按创建时间倒序排列，支持分页
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param page 页码，从0开始，默认值为0
    // @param size 每页大小，默认值为20
    // @return Result<Page<NotificationResponse>> 统一响应，包含分页的通知列表
    @GetMapping
    public Result<Page<NotificationResponse>> getNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用通知服务分页查询通知列表并返回
        return Result.success(notificationService.getNotifications(userId, page, size));
    }

    // 获取未读通知数量接口
    // 返回当前用户的未读通知总数，用于前端显示未读角标
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @return Result<Long> 统一响应，包含未读通知数量
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount(Authentication authentication) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用通知服务查询未读通知数量并返回
        return Result.success(notificationService.getUnreadCount(userId));
    }

    // 标记单条通知为已读接口
    // 将指定的通知标记为已读状态，只能操作自己的通知
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param notificationId 通知ID，作为路径变量
    // @return Result<Void> 统一响应，无返回数据
    @PutMapping("/{notificationId}/read")
    public Result<Void> markAsRead(
            Authentication authentication,
            @PathVariable Long notificationId) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用通知服务将指定通知标记为已读
        notificationService.markAsRead(notificationId, userId);
        // 返回成功响应，无数据
        return Result.success();
    }

    // 标记全部通知为已读接口
    // 将当前用户的所有未读通知一次性标记为已读状态
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @return Result<Void> 统一响应，无返回数据
    @PutMapping("/read-all")
    public Result<Void> markAllAsRead(Authentication authentication) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用通知服务将所有未读通知标记为已读
        notificationService.markAllAsRead(userId);
        // 返回成功响应，无数据
        return Result.success();
    }
}
