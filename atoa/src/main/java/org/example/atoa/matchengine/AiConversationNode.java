// AI对话节点：LangGraph4j工作流中的多轮对话节点
// 功能：模拟求职者Agent和招聘者Agent之间的多轮对话，通过AI生成对话内容
// 流程：招聘方开场 → 求职方回应 → 招聘方追问 → 循环最多4轮 → 生成对话摘要
// 对话结果用于后续的匹配评估和报告生成
package org.example.atoa.matchengine;

// Jackson JSON库：用于解析AI返回的JSON格式摘要
import com.fasterxml.jackson.databind.JsonNode;
// Jackson ObjectMapper：JSON与Java对象的转换工具
import com.fasterxml.jackson.databind.ObjectMapper;
// LangChain4j聊天语言模型接口
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// @Slf4j：自动生成日志对象
@Slf4j
public class AiConversationNode {

    // Jackson对象映射器，用于解析AI返回的JSON格式摘要
    // 静态常量，所有实例共享同一个ObjectMapper（线程安全）
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    // 最大对话轮次数，防止无限对话消耗资源
    private static final int MAX_ROUNDS = 4;
    // AI生成失败时的最大重试次数
    private static final int MAX_RETRIES = 2;

    // LangChain4j聊天模型，用于生成AI对话内容
    private final ChatLanguageModel chatModel;

    // 构造函数：注入聊天模型
    public AiConversationNode(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    // 执行多轮对话的核心方法
    // 参数：state-当前匹配状态，包含简历文本、岗位文本等
    // 返回：更新后的状态Map，包含对话日志、摘要和阶段标记
    public Map<String, Object> apply(MatchState state) {
        // 记录对话开始日志
        log.info("[ai_conversation] Starting multi-round conversation: resumeId={}, jobId={}",
                state.resumeId(), state.jobId());

        // 如果AI模型不可用，跳过对话阶段
        if (chatModel == null) {
            log.warn("[ai_conversation] AI model not available, skipping conversation");
            // 返回跳过状态，不中断整个工作流
            return Map.of(
                    MatchState.STAGE, "CONVERSATION_SKIPPED",           // 阶段标记：对话已跳过
                    MatchState.CONVERSATION_LOG, "AI模型不可用，跳过对话",  // 对话日志
                    MatchState.CONVERSATION_SUMMARY, "AI不可用，无对话摘要" // 对话摘要
            );
        }

        // 存储所有对话轮次的列表
        List<ConversationRound> rounds = new ArrayList<>();
        // 对话日志构建器，用于拼接完整的对话文本
        StringBuilder conversationLog = new StringBuilder();

        try {
            // ========== 招聘方开场 ==========
            // 生成招聘方的开场白，使用PromptTemplate构建提示词
            String recruiterFirstMsg = generateWithRetry(
                    PromptTemplate.recruiterConversation(
                            state.resumeText(), state.jobText(), "", "（开场）"  // 空历史和开场标记
                    )
            );
            // 如果开场白生成失败，走降级逻辑
            if (recruiterFirstMsg == null) {
                return conversationFallback(state, "招聘方AI开场失败");
            }

            // 记录招聘方开场轮次
            rounds.add(new ConversationRound(1, "RECRUITER_AGENT", recruiterFirstMsg));
            // 将开场白追加到对话日志
            appendToLog(conversationLog, 1, "RECRUITER_AGENT", recruiterFirstMsg);

            // ========== 多轮对话循环 ==========
            for (int round = 1; round <= MAX_ROUNDS; round++) {
                // 求职者回应：基于简历、岗位、对话历史和招聘方最新消息生成
                String seekerMsg = generateWithRetry(
                        PromptTemplate.seekerConversation(
                                state.resumeText(), state.jobText(),      // 简历和岗位文本
                                conversationLog.toString(),               // 对话历史
                                rounds.get(rounds.size() - 1).content     // 招聘方最新消息
                        )
                );
                // 求职者生成失败，中断对话
                if (seekerMsg == null) break;

                // 记录求职者轮次（偶数编号）
                rounds.add(new ConversationRound(round * 2, "SEEKER_AGENT", seekerMsg));
                // 追加到对话日志
                appendToLog(conversationLog, round * 2, "SEEKER_AGENT", seekerMsg);

                // 招聘方追问：基于对话历史和求职者最新回应生成
                String recruiterMsg = generateWithRetry(
                        PromptTemplate.recruiterConversation(
                                state.resumeText(), state.jobText(),      // 简历和岗位文本
                                conversationLog.toString(),               // 对话历史
                                seekerMsg                                  // 求职者最新消息
                        )
                );
                // 招聘方生成失败，中断对话
                if (recruiterMsg == null) break;

                // 记录招聘方轮次（奇数编号）
                rounds.add(new ConversationRound(round * 2 + 1, "RECRUITER_AGENT", recruiterMsg));
                // 追加到对话日志
                appendToLog(conversationLog, round * 2 + 1, "RECRUITER_AGENT", recruiterMsg);

                // 检查是否应该提前终止对话（如双方达成一致）
                if (shouldTerminate(seekerMsg, recruiterMsg)) {
                    log.info("[ai_conversation] Early termination at round {}", round);
                    break;  // 提前退出循环
                }
            }

            // ========== 生成对话摘要 ==========
            String summary = generateSummary(conversationLog.toString());

            // 构建AI日志条目
            String aiLog = String.format("[ai_conversation] rounds=%d summary=%s",
                    rounds.size(), summary != null ? "generated" : "failed");

            // 构建返回结果Map
            Map<String, Object> result = new LinkedHashMap<>();
            result.put(MatchState.STAGE, "CONVERSATION_COMPLETED");                        // 阶段标记：对话完成
            result.put(MatchState.CONVERSATION_LOG, conversationLog.toString());             // 完整对话日志
            result.put(MatchState.CONVERSATION_SUMMARY, summary != null ? summary : "摘要生成失败"); // 对话摘要
            result.put(MatchState.AI_LOG, state.aiLog() + "\n" + aiLog);                   // 追加AI日志
            return result;

        } catch (Exception e) {
            // 对话过程异常，走降级逻辑
            log.error("[ai_conversation] Conversation failed: {}", e.getMessage());
            return conversationFallback(state, e.getMessage());
        }
    }

    // 带重试的AI生成方法
    // 最多重试MAX_RETRIES次，每次失败后等待递增时间
    private String generateWithRetry(String prompt) {
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                // 调用AI模型生成回复
                return chatModel.generate(prompt);
            } catch (Exception e) {
                // 记录重试日志
                log.warn("[ai_conversation] Generate attempt {} failed: {}", attempt + 1, e.getMessage());
                // 达到最大重试次数，返回null
                if (attempt == MAX_RETRIES) return null;
                // 等待递增时间后重试（1秒、2秒...）
                try { Thread.sleep(1000L * (attempt + 1)); } catch (InterruptedException ignored) {
                    // 线程被中断，恢复中断标志位并返回null
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        // 所有尝试都失败，返回null
        return null;
    }

    // 判断对话是否应该提前终止
    // 检查双方消息中是否包含终止关键词
    private boolean shouldTerminate(String seekerMsg, String recruiterMsg) {
        // 任一消息为null，应该终止
        if (seekerMsg == null || recruiterMsg == null) return true;
        // 合并双方消息并转小写，便于关键词匹配
        String combined = (seekerMsg + " " + recruiterMsg).toLowerCase();
        // 检查是否包含终止关键词
        return combined.contains("结束对话") || combined.contains("无需继续")
                || combined.contains("达成一致") || combined.contains("没有更多问题");
    }

    // 生成对话摘要
    // 调用AI对完整对话进行总结，提取共识、分歧、最终判断和置信度
    private String generateSummary(String conversationLog) {
        try {
            // 使用PromptTemplate构建摘要提示词
            String prompt = PromptTemplate.conversationSummary(conversationLog);
            // 调用AI生成摘要
            String response = chatModel.generate(prompt);
            // 从AI响应中提取JSON部分
            String json = extractJson(response);
            // 解析JSON为树结构
            JsonNode node = OBJECT_MAPPER.readTree(json);
            // 格式化摘要字符串：共识 | 分歧 | 判断 | 置信度
            return String.format("共识:%s | 分歧:%s | 判断:%s | 置信度:%.1f",
                    node.path("consensus").asText(""),          // 共识内容，默认空串
                    node.path("disagreement").asText(""),       // 分歧内容
                    node.path("final_judgment").asText(""),    // 最终判断
                    node.path("confidence").asDouble(0.5));    // 置信度，默认0.5
        } catch (Exception e) {
            // 摘要生成失败，记录警告日志
            log.warn("[ai_conversation] Summary generation failed: {}", e.getMessage());
            return null;
        }
    }

    // 对话降级处理：当对话无法正常完成时的兜底方案
    // 返回降级状态，不中断整个匹配工作流
    private Map<String, Object> conversationFallback(MatchState state, String reason) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(MatchState.STAGE, "CONVERSATION_FALLBACK");                             // 阶段标记：对话降级
        result.put(MatchState.CONVERSATION_LOG, "对话未能完成: " + reason);                   // 降级原因
        result.put(MatchState.CONVERSATION_SUMMARY, "对话异常终止: " + reason);               // 摘要
        result.put(MatchState.AI_LOG, state.aiLog() + "\n[ai_conversation] fallback: " + reason); // AI日志
        return result;
    }

    // 追加对话记录到日志构建器
    // 格式：[Round N][SPEAKER]: content
    private void appendToLog(StringBuilder log, int round, String speaker, String content) {
        // 非首条记录前添加换行符
        if (!log.isEmpty()) log.append("\n");
        // 格式化并追加对话记录
        log.append(String.format("[Round %d][%s]: %s", round, speaker, content));
    }

    // 从AI响应文本中提取JSON部分
    // AI可能在JSON前后添加说明文字，此方法提取第一个{到最后一个}之间的内容
    private String extractJson(String text) {
        // 找到第一个左花括号的位置
        int start = text.indexOf('{');
        // 找到最后一个右花括号的位置
        int end = text.lastIndexOf('}');
        // 如果找到了有效的JSON范围
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);  // 提取JSON字符串
        }
        // 没有找到JSON，返回原始文本
        return text;
    }

    // 对话轮次记录：不可变数据载体
    public record ConversationRound(int round, String speaker, String content) {}
}
