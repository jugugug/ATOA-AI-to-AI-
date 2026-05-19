// AI服务：封装AI模型调用，提供超时控制、重试机制、速率限制和调用日志
// 核心功能：统一管理所有AI调用入口，确保调用安全可控
// 设计要点：
//   1. 超时控制：通过Future+ExecutorService实现，默认30秒超时，防止AI调用无限等待
//   2. 重试机制：失败后自动重试，最多2次，间隔递增
//   3. 速率限制：通过AiRateLimiter控制每分钟调用次数
//   4. 调用日志：通过AiCallLogger记录每次调用的详细信息
package org.example.atoa.matchengine;

// LangChain4j聊天语言模型接口
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;
// Spring自动注入注解，required=false表示Bean不存在时不报错
import org.springframework.beans.factory.annotation.Autowired;
// Spring组件注解，将该类注册为Spring Bean
import org.springframework.stereotype.Component;

import java.util.concurrent.*;

// @Slf4j：自动生成日志对象
@Slf4j
// @Component：注册为Spring Bean，其他类可通过依赖注入使用
@Component
public class AiService {

    // 默认超时时间：30秒，AI调用超过此时间将被中断
    private static final long DEFAULT_TIMEOUT_MS = 30_000;
    // 默认最大重试次数：2次（总共最多3次尝试）
    private static final int DEFAULT_MAX_RETRIES = 2;

    // LangChain4j聊天模型实例，实际的AI调用入口
    private final ChatLanguageModel chatModel;
    // AI调用日志记录器，记录每次调用的详细信息
    private final AiCallLogger callLogger;
    // AI速率限制器，控制每分钟调用次数
    private final AiRateLimiter rateLimiter;
    // 超时执行器：使用缓存线程池，按需创建线程，空闲线程60秒后回收
    // 用于将AI调用提交到独立线程，通过Future实现超时控制
    private final ExecutorService timeoutExecutor;

    // Spring自动注入构造函数
    // @Autowired(required = false)：当没有配置AI模型时（如DashScope API Key未配置），不会导致启动失败
    @Autowired(required = false)
    public AiService(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;                                     // AI模型实例
        this.callLogger = new AiCallLogger();                           // 默认日志记录器（最多1000条）
        this.rateLimiter = new AiRateLimiter();                         // 默认速率限制器（每分钟30次）
        this.timeoutExecutor = Executors.newCachedThreadPool();         // 缓存线程池
    }

    // 自定义参数构造函数（用于测试或特殊配置）
    public AiService(ChatLanguageModel chatModel, long timeoutMs, int maxCallsPerMinute) {
        this.chatModel = chatModel;                                     // AI模型实例
        this.callLogger = new AiCallLogger();                           // 日志记录器
        this.rateLimiter = new AiRateLimiter(maxCallsPerMinute);        // 自定义速率限制
        this.timeoutExecutor = Executors.newCachedThreadPool();         // 缓存线程池
    }

    // 简化版AI生成方法：使用默认超时和重试次数
    // 参数：node-调用节点名称（用于日志标识）, prompt-提示词
    public String generate(String node, String prompt) {
        return generate(node, prompt, DEFAULT_TIMEOUT_MS, DEFAULT_MAX_RETRIES);
    }

    // 完整版AI生成方法：带超时控制和重试机制
    // 核心流程：检查模型可用性 → 速率限制 → 带超时调用 → 失败重试 → 记录日志
    public String generate(String node, String prompt, long timeoutMs, int maxRetries) {
        // 检查AI模型是否可用
        if (chatModel == null) {
            log.warn("[AiService] AI model not available for node: {}", node);
            return null;  // 模型不可用，返回null
        }

        // 尝试获取速率限制许可
        if (!rateLimiter.tryAcquire()) {
            log.warn("[AiService] Rate limit exceeded for node: {}", node);
            // 记录被限流的调用
            callLogger.log(node, prompt, "RATE_LIMITED", 0, false);
            return null;  // 超出速率限制，返回null
        }

        // 保存最后一次异常，用于最终日志记录
        Exception lastException = null;
        // 重试循环：最多maxRetries+1次尝试（0到maxRetries）
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                // 记录调用开始时间
                long startTime = System.currentTimeMillis();

                // 将AI调用提交到独立线程，获取Future对象
                Future<String> future = timeoutExecutor.submit(() -> chatModel.generate(prompt));

                // 等待AI响应，设置超时时间
                String response = future.get(timeoutMs, TimeUnit.MILLISECONDS);
                // 计算调用耗时
                long elapsed = System.currentTimeMillis() - startTime;

                // 记录成功的调用日志
                callLogger.log(node, prompt, response, elapsed, true);
                return response;  // 返回AI响应

            } catch (TimeoutException e) {
                // AI调用超时，记录警告
                log.warn("[AiService] Timeout on attempt {} for node {}: {}ms", attempt + 1, node, timeoutMs);
                lastException = e;
            } catch (InterruptedException e) {
                // 线程被中断（如应用关闭），恢复中断标志位
                Thread.currentThread().interrupt();
                log.warn("[AiService] Interrupted for node: {}", node);
                // 记录中断日志
                callLogger.log(node, prompt, "INTERRUPTED", 0, false);
                return null;
            } catch (ExecutionException e) {
                // AI调用执行异常（如网络错误、API错误等）
                log.warn("[AiService] Error on attempt {} for node {}: {}", attempt + 1, node, e.getCause().getMessage());
                lastException = e;
            }

            // 如果还有重试机会，等待递增时间后重试
            if (attempt < maxRetries) {
                try {
                    // 递增等待：1秒、2秒、3秒...
                    Thread.sleep(1000L * (attempt + 1));
                } catch (InterruptedException e) {
                    // 等待期间被中断
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }

        // 所有重试都失败，记录失败日志
        callLogger.log(node, prompt, "FAILED: " + (lastException != null ? lastException.getMessage() : "unknown"),
                0, false);
        return null;  // 返回null表示调用失败
    }

    // 获取AI调用日志记录器
    public AiCallLogger getCallLogger() {
        return callLogger;
    }

    // 获取AI速率限制器
    public AiRateLimiter getRateLimiter() {
        return rateLimiter;
    }
}
