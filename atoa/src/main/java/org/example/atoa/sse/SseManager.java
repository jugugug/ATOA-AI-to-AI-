// SSE 管理器：管理 Server-Sent Events 连接的生命周期，支持实时推送匹配进度和通知给在线用户
package org.example.atoa.sse;

// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入 Spring 组件注解
import org.springframework.stereotype.Component;
// 导入 Spring 的 SSE 发射器，用于向客户端推送事件流
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

// 导入 IO 异常类
import java.io.IOException;
// 导入 Map 接口
import java.util.Map;
// 导入并发安全的 HashMap，支持高并发场景下的连接管理
import java.util.concurrent.ConcurrentHashMap;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 注册为 Spring 组件
@Component
// SSE 管理器类，负责创建、维护和清理 SSE 长连接，以及向指定用户推送事件
public class SseManager {

    // SSE 连接超时时间：5 分钟（300,000 毫秒），超时后连接自动关闭
    private static final long SSE_TIMEOUT = 300_000L;

    // 用户 ID 到 SseEmitter 的映射表，使用 ConcurrentHashMap 保证线程安全
    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    // 为指定用户创建新的 SSE 连接，如果已有旧连接则先关闭
    public SseEmitter createEmitter(Long userId) {
        // 先移除该用户的旧连接（如果存在），确保每个用户只有一个活跃连接
        removeEmitter(userId);

        // 创建新的 SseEmitter 实例，设置超时时间
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        // 注册连接完成回调：客户端主动关闭连接时触发
        emitter.onCompletion(() -> {
            // 记录调试日志
            log.debug("SSE completed for userId={}", userId);
            // 从映射表中移除该连接（仅当映射表中的值与当前 emitter 相同时才移除，防止误删新连接）
            emitters.remove(userId, emitter);
        });

        // 注册超时回调：连接超过 SSE_TIMEOUT 未活动时触发
        emitter.onTimeout(() -> {
            // 记录调试日志
            log.debug("SSE timeout for userId={}", userId);
            // 从映射表中移除超时的连接
            emitters.remove(userId, emitter);
        });

        // 注册错误回调：连接发生异常时触发
        emitter.onError(e -> {
            // 记录调试日志，包含异常消息
            log.debug("SSE error for userId={}: {}", userId, e.getMessage());
            // 从映射表中移除异常的连接
            emitters.remove(userId, emitter);
        });

        // 将新创建的 emitter 放入映射表，建立用户ID与连接的绑定关系
        emitters.put(userId, emitter);
        // 记录信息日志，标记新连接已创建
        log.info("SSE emitter created for userId={}", userId);
        // 返回创建的 emitter 给控制器，由 Spring MVC 处理 SSE 响应
        return emitter;
    }

    // 移除指定用户的 SSE 连接，先从映射表删除再关闭连接
    public void removeEmitter(Long userId) {
        // 从映射表中移除并获取旧的 emitter
        SseEmitter old = emitters.remove(userId);
        // 如果存在旧连接，优雅地关闭它
        if (old != null) {
            // 调用 complete() 正常关闭连接，客户端会收到连接结束事件
            old.complete();
        }
    }

    // 向指定用户推送 SSE 事件（无注释），返回是否推送成功
    public boolean sendEvent(Long userId, String eventName, Object data) {
        // 从映射表中获取该用户的 emitter
        SseEmitter emitter = emitters.get(userId);
        // 如果用户不在线（没有活跃的 SSE 连接），记录日志并返回 false
        if (emitter == null) {
            // 记录调试日志，说明事件被丢弃
            log.debug("No SSE emitter for userId={}, event={} dropped", userId, eventName);
            // 返回 false 表示推送失败
            return false;
        }

        try {
            // 构建 SSE 事件并发送：设置事件名称和数据
            emitter.send(SseEmitter.event()
                    // 设置事件名称，客户端通过 addEventListener 监听特定名称的事件
                    .name(eventName)
                    // 设置事件数据，自动序列化为 JSON
                    .data(data));
            // 推送成功，返回 true
            return true;
        } catch (IOException e) {
            // 推送失败（如客户端已断开连接），记录警告日志
            log.warn("SSE send failed for userId={}, removing emitter: {}", userId, e.getMessage());
            // 从映射表中移除失效的连接
            emitters.remove(userId, emitter);
            // 标记连接异常终止，通知 Spring MVC 清理资源
            emitter.completeWithError(e);
            // 返回 false 表示推送失败
            return false;
        }
    }

    // 向指定用户推送 SSE 事件（带注释），注释不会发送给客户端但会出现在事件流中用于调试
    public boolean sendEvent(Long userId, String eventName, String comment, Object data) {
        // 从映射表中获取该用户的 emitter
        SseEmitter emitter = emitters.get(userId);
        // 如果用户不在线，返回 false
        if (emitter == null) return false;

        try {
            // 构建 SSE 事件并发送：设置事件名称、注释和数据
            emitter.send(SseEmitter.event()
                    // 设置事件名称
                    .name(eventName)
                    // 设置事件注释，用于 SSE 流中的注释行（以冒号开头），客户端通常忽略
                    .comment(comment)
                    // 设置事件数据
                    .data(data));
            // 推送成功
            return true;
        } catch (IOException e) {
            // 推送失败时记录警告日志
            log.warn("SSE send failed for userId={}: {}", userId, e.getMessage());
            // 移除失效连接
            emitters.remove(userId, emitter);
            // 标记连接异常终止
            emitter.completeWithError(e);
            // 返回 false
            return false;
        }
    }

    // 获取当前活跃的 SSE 连接数量，用于监控和健康检查
    public int getActiveConnectionCount() {
        // 返回映射表中的连接数
        return emitters.size();
    }

    // 检查指定用户是否有活跃的 SSE 连接
    public boolean isConnected(Long userId) {
        // 检查映射表中是否包含该用户的连接
        return emitters.containsKey(userId);
    }
}
