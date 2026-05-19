// 匹配报告节点：LangGraph4j工作流中的最终报告生成节点
// 功能：基于AI分析结果和规则评分，生成完整的匹配报告
// 流程：尝试AI生成报告 → 解析JSON → 格式化报告 → 确定匹配结果
// 降级：AI不可用时，基于规则评分生成简化版报告
package org.example.atoa.matchengine;

// Jackson JSON节点类，用于解析AI返回的JSON
import com.fasterxml.jackson.databind.JsonNode;
// Jackson对象映射器
import com.fasterxml.jackson.databind.ObjectMapper;
// LangChain4j聊天语言模型接口
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;

// @Slf4j：自动生成日志对象
@Slf4j
public class MatchReportNode {

    // Jackson对象映射器，用于解析AI返回的JSON格式报告
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // LangChain4j聊天模型，用于生成AI匹配报告
    private final ChatLanguageModel chatModel;

    // 构造函数：注入聊天模型
    public MatchReportNode(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
    }

    // 执行报告生成的核心方法
    // 参数：state-当前匹配状态，包含所有评分和评估结果
    // 返回：更新后的状态Map，包含完整匹配报告和匹配结果
    public Map<String, Object> apply(MatchState state) {
        // 记录报告生成开始日志
        log.info("[match_report] Generating match report: resumeId={}, jobId={}",
                state.resumeId(), state.jobId());

        // 如果AI模型不可用，生成基于规则的降级报告
        if (chatModel == null) {
            log.warn("[match_report] AI model not available, generating rule-based report");
            return generateFallbackReport(state);
        }

        // 使用PromptTemplate构建报告生成提示词，传入所有评分和评估数据
        String prompt = PromptTemplate.matchReport(
                state.resumeText(), state.jobText(),                       // 简历和岗位文本
                state.skillMatchScore(), state.experienceScore(),           // 技能和经验评分
                state.educationScore(), state.overallScore(),               // 学历和综合评分
                state.seekerEvaluation(), state.seekerRisk(),               // 求职者评估和风险
                state.recruiterEvaluation(), state.recruiterRisk(),         // 招聘者评估和风险
                state.conversationSummary(), state.riskPenalty()            // 对话摘要和风险扣分
        );

        try {
            // 记录AI调用开始时间
            long startTime = System.currentTimeMillis();
            // 调用AI生成报告
            String response = chatModel.generate(prompt);
            // 计算AI调用耗时
            long elapsed = System.currentTimeMillis() - startTime;
            // 记录AI报告生成耗时
            log.info("[match_report] AI report generated in {}ms", elapsed);

            // 解析AI返回的报告
            Map<String, Object> result = parseReport(response, state, elapsed);
            // 设置阶段为完成
            result.put(MatchState.STAGE, "COMPLETED");
            return result;
        } catch (Exception e) {
            // AI报告生成失败，走降级逻辑
            log.error("[match_report] AI report generation failed: {}", e.getMessage());
            return generateFallbackReport(state);
        }
    }

    // 解析AI返回的JSON格式报告，格式化为可读的匹配报告
    private Map<String, Object> parseReport(String response, MatchState state, long elapsed) {
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            // 从AI响应中提取JSON部分
            String json = extractJson(response);
            // 解析JSON为树结构
            JsonNode node = OBJECT_MAPPER.readTree(json);

            // 提取AI报告的各部分内容
            String overview = node.path("overview").asText("");              // 匹配概述
            String advantages = node.path("advantages").asText("");          // 优势分析
            String risks = node.path("risks").asText("");                    // 风险分析
            String skillAssessment = node.path("skill_assessment").asText("");  // 技能评估
            String experienceAssessment = node.path("experience_assessment").asText("");  // 经验评估
            String recommendation = node.path("recommendation").asText("");  // 综合建议

            // 格式化完整匹配报告，使用文本块（text block）模板
            String fullReport = String.format("""
                    ========== 匹配报告 ==========
                    
                    【匹配概述】
                    %s
                    
                    【优势分析】
                    %s
                    
                    【风险分析】⚠️
                    %s
                    
                    【技能评估】
                    %s
                    
                    【经验评估】
                    %s
                    
                    【综合建议】
                    %s
                    
                    ========== 评分详情 ==========
                    规则评分: 技能%.1f | 经验%.1f | 学历%.1f
                    综合评分: %.1f/100
                    风险扣分: -%.1f
                    
                    ========== 双方评估 ==========
                    求职者评估: %s
                    求职者风险: %s
                    招聘方评估: %s
                    招聘方风险: %s
                    
                    ========== AI对话摘要 ==========
                    %s
                    """.formatted(overview, advantages, risks, skillAssessment,  // AI生成的内容
                    experienceAssessment, recommendation,
                    state.skillMatchScore(), state.experienceScore(),  // 规则评分
                    state.educationScore(), state.overallScore(), state.riskPenalty(),
                    state.seekerEvaluation(), state.seekerRisk(),     // 双方评估
                    state.recruiterEvaluation(), state.recruiterRisk(),
                    state.conversationSummary()));                     // 对话摘要

            // 将完整报告放入结果Map
            result.put(MatchState.MATCH_REPORT, fullReport);

            // 根据评分和双方意愿确定匹配结果
            String matchResult = determineMatchResult(state);
            result.put(MatchState.MATCH_RESULT, matchResult);

            // 构建AI日志条目
            String aiLog = String.format("[match_report] elapsed=%dms result=%s", elapsed, matchResult);
            result.put(MatchState.AI_LOG, state.aiLog() + "\n" + aiLog);

        } catch (Exception e) {
            // JSON解析失败，走降级逻辑
            log.warn("[match_report] Failed to parse AI report, generating fallback: {}", e.getMessage());
            result.putAll(generateFallbackReport(state));
        }

        return result;
    }

    // 根据评分、风险扣分和双方意愿确定匹配结果等级
    // HIGHLY_MATCHED > MATCHED > PARTIALLY_MATCHED > NOT_MATCHED
    private String determineMatchResult(MatchState state) {
        // 获取综合评分
        double score = state.overallScore();
        // 获取风险扣分
        double penalty = state.riskPenalty();
        // 获取求职者是否愿意申请
        boolean seekerWill = state.seekerWillApply();
        // 获取招聘者是否初筛通过
        boolean recruiterShort = state.recruiterShortlisted();

        // 计算调整后评分 = 综合评分 - 风险扣分
        double adjustedScore = score - penalty;

        // 根据调整后评分和双方意愿确定匹配等级
        if (adjustedScore >= 80 && seekerWill && recruiterShort) {
            return "HIGHLY_MATCHED";         // 高度匹配：评分≥80且双方都同意
        } else if (adjustedScore >= 60 && (seekerWill || recruiterShort)) {
            return "MATCHED";                // 匹配：评分≥60且至少一方同意
        } else if (adjustedScore >= 40) {
            return "PARTIALLY_MATCHED";      // 部分匹配：评分≥40
        } else {
            return "NOT_MATCHED";            // 不匹配：评分<40
        }
    }

    // 生成基于规则的降级报告（AI不可用时的兜底方案）
    private Map<String, Object> generateFallbackReport(MatchState state) {
        Map<String, Object> result = new LinkedHashMap<>();

        // 计算调整后评分
        double adjustedScore = state.overallScore() - state.riskPenalty();
        // 确定匹配结果（降级版只看评分，不看双方意愿）
        String matchResult;
        if (adjustedScore >= 80) matchResult = "HIGHLY_MATCHED";        // 高度匹配
        else if (adjustedScore >= 60) matchResult = "MATCHED";          // 匹配
        else if (adjustedScore >= 40) matchResult = "PARTIALLY_MATCHED"; // 部分匹配
        else matchResult = "NOT_MATCHED";                                // 不匹配

        // 格式化降级版报告
        String report = String.format("""
                ========== 匹配报告（规则生成） ==========
                
                综合评分: %.1f/100（风险扣分: -%.1f）
                匹配结果: %s
                
                技能匹配: %.1f/100
                经验匹配: %.1f/100
                学历匹配: %.1f/100
                
                求职者意愿: %s
                招聘方初筛: %s
                
                求职者评估: %s
                招聘方评估: %s
                """.formatted(adjustedScore, state.riskPenalty(), matchResult,
                state.skillMatchScore(), state.experienceScore(), state.educationScore(),
                state.seekerWillApply() ? "有意向" : "无意向",    // 求职者意愿
                state.recruiterShortlisted() ? "通过" : "未通过",  // 招聘方初筛
                state.seekerEvaluation(), state.recruiterEvaluation()));

        // 将降级报告放入结果Map
        result.put(MatchState.MATCH_REPORT, report);
        result.put(MatchState.MATCH_RESULT, matchResult);
        result.put(MatchState.STAGE, "COMPLETED");  // 即使降级也标记为完成
        result.put(MatchState.AI_LOG, state.aiLog() + "\n[match_report] fallback: rule-based report");

        return result;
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
}
