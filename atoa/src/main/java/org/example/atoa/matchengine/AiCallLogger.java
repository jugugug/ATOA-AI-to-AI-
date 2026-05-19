// AI调用日志记录器：记录每次AI调用的详细信息，用于监控和统计
// 功能：记录调用节点、提示词、响应、耗时、Token数、成功状态等
// 使用线程安全的ConcurrentLinkedQueue存储记录，支持并发写入
package org.example.atoa.matchengine;

// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

// @Slf4j：自动生成日志对象
@Slf4j
public class AiCallLogger {

    // 线程安全的队列，存储所有AI调用记录
    // 使用ConcurrentLinkedQueue而非ArrayList，支持多线程并发写入（AI匹配是异步的）
    private final ConcurrentLinkedQueue<CallRecord> records = new ConcurrentLinkedQueue<>();
    // 最大记录数限制，防止内存溢出
    private final int maxRecords;

    // 默认构造函数：最多保存1000条调用记录
    public AiCallLogger() {
        this(1000);
    }

    // 带参数构造函数：自定义最大记录数
    public AiCallLogger(int maxRecords) {
        this.maxRecords = maxRecords;
    }

    // 记录一次AI调用的完整信息
    // 参数：node-调用节点名称, prompt-提示词, response-AI响应, elapsedMs-耗时毫秒,
    //       promptTokens-输入Token数, completionTokens-输出Token数, success-是否成功
    public CallRecord log(String node, String prompt, String response,
                           long elapsedMs, int promptTokens, int completionTokens, boolean success) {
        // 创建调用记录对象
        CallRecord record = new CallRecord(
                node, prompt, response, elapsedMs,     // 节点名、提示词、响应、耗时
                promptTokens, completionTokens, success, // Token统计、成功状态
                LocalDateTime.now()                     // 调用时间戳
        );
        // 将记录添加到队列
        records.add(record);
        // 如果记录数超过最大限制，移除最早的记录（队列头部）
        while (records.size() > maxRecords) {
            records.poll();  // 从队列头部移除一条
        }

        // 根据成功/失败记录不同级别的日志
        if (success) {
            // 成功：INFO级别，记录节点、耗时、Token使用量
            log.info("[AI_CALL] node={} elapsed={}ms tokens={}/{} success=true",
                    node, elapsedMs, promptTokens, completionTokens);
        } else {
            // 失败：WARN级别，记录节点和耗时
            log.warn("[AI_CALL] node={} elapsed={}ms success=false", node, elapsedMs);
        }

        // 返回创建的记录对象
        return record;
    }

    // 简化版日志记录：不包含Token统计信息
    // 适用于无法获取Token数的场景
    public CallRecord log(String node, String prompt, String response, long elapsedMs, boolean success) {
        // Token数默认传0
        return log(node, prompt, response, elapsedMs, 0, 0, success);
    }

    // 获取最近N条调用记录
    public List<CallRecord> getRecentRecords(int count) {
        // 将ConcurrentLinkedQueue转为ArrayList（复制一份快照）
        List<CallRecord> all = new ArrayList<>(records);
        // 计算起始索引，确保不越界
        int from = Math.max(0, all.size() - count);
        // 返回最后count条记录的子列表
        return all.subList(from, all.size());
    }

    // 获取总调用次数
    public int getTotalCalls() {
        return records.size();
    }

    // 获取失败调用次数
    public int getFailedCalls() {
        // 过滤出success=false的记录并计数
        return (int) records.stream().filter(r -> !r.success).count();
    }

    // 获取平均调用耗时（毫秒）
    public double getAverageElapsedMs() {
        return records.stream()
                .mapToLong(r -> r.elapsedMs)    // 提取每条记录的耗时
                .average()                       // 计算平均值
                .orElse(0);                      // 无记录时返回0
    }

    // AI调用记录：不可变数据载体，存储单次AI调用的完整信息
    public record CallRecord(
            String node,              // 调用节点名称（如seeker_evaluate、recruiter_screen等）
            String prompt,            // 发送给AI的提示词
            String response,          // AI返回的响应文本
            long elapsedMs,           // 调用耗时（毫秒）
            int promptTokens,         // 输入Token数量
            int completionTokens,     // 输出Token数量
            boolean success,          // 调用是否成功
            LocalDateTime timestamp   // 调用时间戳
    ) {}
}
