// SSE 控制器：提供 SSE 连接建立端点，基于 Undertow NIO 支持高并发长连接
package org.example.atoa.sse;

// 导入 Lombok 的 RequiredArgsConstructor 注解
import lombok.RequiredArgsConstructor;
// 导入 HTTP 媒体类型常量，用于指定 SSE 的 Content-Type
import org.springframework.http.MediaType;
// 导入 Spring Security 认证对象，用于获取当前登录用户信息
import org.springframework.security.core.Authentication;
// 导入 GET 请求映射注解
import org.springframework.web.bind.annotation.GetMapping;
// 导入请求路径映射注解
import org.springframework.web.bind.annotation.RequestMapping;
// 导入 REST 控制器注解
import org.springframework.web.bind.annotation.RestController;
// 导入 SSE 发射器，用于向客户端推送事件流
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

// 标记为 REST 控制器，返回值自动序列化为 JSON
@RestController
// 设置该控制器的基础路径为 /sse
@RequestMapping("/sse")
// 自动生成包含 final 字段的构造函数
@RequiredArgsConstructor
// SSE 控制器类，提供客户端建立 SSE 长连接的端点
public class SseController {

    // 注入 SSE 管理器，负责创建和管理 SSE 连接
    private final SseManager sseManager;

    // SSE 连接建立端点，客户端通过 GET 请求建立长连接
    @GetMapping(value = "/connect", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    // authentication 参数由 Spring Security 自动注入，包含当前登录用户信息
    public SseEmitter connect(Authentication authentication) {
        // 从认证对象中获取用户 ID（在 JwtAuthenticationFilter 中设置为 principal）
        Long userId = (Long) authentication.getPrincipal();
        // 通过 SSE 管理器创建并返回该用户的 SSE 连接
        return sseManager.createEmitter(userId);
    }
}
