// AI速率限制器：控制AI调用的频率，防止短时间内过多调用导致API限流或成本失控
// 实现方式：基于分钟级滑动窗口的计数器，每分钟最多允许N次调用
// 使用ConcurrentHashMap + AtomicInteger保证线程安全（AI匹配是异步并发执行的）
package org.example.atoa.matchengine;

// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// @Slf4j：自动生成日志对象
@Slf4j
public class AiRateLimiter {

    // 每分钟最大允许调用次数
    private final int maxCallsPerMinute;
    // 分钟级计数器Map：Key为分钟时间戳，Value为该分钟的调用计数
    // 使用ConcurrentHashMap保证多线程安全
    private final ConcurrentHashMap<Long, AtomicInteger> minuteCounters = new ConcurrentHashMap<>();

    // 默认构造函数：每分钟最多30次调用
    public AiRateLimiter() {
        this(30);
    }

    // 带参数构造函数：自定义每分钟最大调用次数
    public AiRateLimiter(int maxCallsPerMinute) {
        this.maxCallsPerMinute = maxCallsPerMinute;
    }

    // 尝试获取调用许可
    // 返回true表示允许调用，false表示已超限
    // 原理：将当前时间戳除以60000得到分钟编号，对该分钟的计数器+1
    public boolean tryAcquire() {
        // 计算当前分钟编号（毫秒时间戳 / 60000）
        long currentMinute = System.currentTimeMillis() / 60000;
        // 获取或创建当前分钟的计数器（原子操作）
        AtomicInteger counter = minuteCounters.computeIfAbsent(currentMinute, k -> new AtomicInteger(0));

        // 清理过期的分钟计数器，避免内存泄漏
        cleanupOldMinutes(currentMinute);

        // 原子递增计数器并获取当前值
        int current = counter.incrementAndGet();
        // 如果当前调用次数超过限制
        if (current > maxCallsPerMinute) {
            // 记录限流警告日志
            log.warn("[AI_RATE_LIMIT] Rate limit exceeded: {}/{} calls in minute {}",
                    current, maxCallsPerMinute, currentMinute);
            // 回退计数器（因为这次调用被拒绝了，不应计入）
            counter.decrementAndGet();
            return false;  // 拒绝调用
        }
        return true;  // 允许调用
    }

    // 获取当前分钟的调用计数
    public int getCurrentCallCount() {
        // 计算当前分钟编号
        long currentMinute = System.currentTimeMillis() / 60000;
        // 获取当前分钟的计数器
        AtomicInteger counter = minuteCounters.get(currentMinute);
        // 返回计数器值，不存在则返回0
        return counter != null ? counter.get() : 0;
    }

    // 清理过期的分钟计数器
    // 只保留当前分钟和上一分钟的计数器，更早的计数器已无意义
    private void cleanupOldMinutes(long currentMinute) {
        // 遍历所有Key，移除比当前分钟早超过1分钟的
        minuteCounters.keySet().removeIf(minute -> minute < currentMinute - 1);
    }
}
