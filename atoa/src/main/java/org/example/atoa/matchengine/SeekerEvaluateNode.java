// 求职者评估节点，从求职者角度评估岗位是否适合自己
// 该节点是 LangGraph4j 工作流中的第二个处理节点
// 通过 AI 模型对岗位进行多维度评估，包括岗位匹配度、薪资竞争力、发展空间、公司稳定性和通勤便利性
// 同时分析四类风险：技能差距风险、薪资不匹配风险、稳定性风险、适应风险
package org.example.atoa.matchengine;

// Jackson 库的 JsonNode 类，用于解析 AI 返回的 JSON 格式响应
import com.fasterxml.jackson.databind.JsonNode;
// Jackson 库的 ObjectMapper 类，用于将 JSON 字符串解析为 JsonNode 树结构
import com.fasterxml.jackson.databind.ObjectMapper;
// LangChain4j 的聊天语言模型接口，用于调用 AI 生成评估
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok 提供的日志注解，自动生成 log 对象
import lombok.extern.slf4j.Slf4j;

// LinkedHashMap 类，保持插入顺序的 Map 实现，用于存储状态更新数据
import java.util.LinkedHashMap;
// Map 接口，用于定义键值对数据结构的通用类型
import java.util.Map;

// 使用 Lombok 的 @Slf4j 注解自动生成日志记录器
@Slf4j
// 求职者评估节点类，实现从求职者视角对岗位进行 AI 评估和风险分析
public class SeekerEvaluateNode {

    // Jackson ObjectMapper 静态实例，用于解析 AI 返回的 JSON 响应
    // 声明为 static final 因为 ObjectMapper 是线程安全的，全局共享一个实例即可
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // LangChain4j 聊天语言模型实例，用于调用 AI 生成评估
    private final ChatLanguageModel chatModel;

    // 构造函数，注入 AI 聊天模型
    // chatModel AI 聊天模型实例，可能为 null（当 AI 未配置时）
    public SeekerEvaluateNode(ChatLanguageModel chatModel) {
        // 将传入的 AI 模型实例赋值给成员变量
        this.chatModel = chatModel;
    }

    // 节点的核心执行方法，被 LangGraph4j 工作流调用
    // state 当前的工作流状态，包含简历文本、职位文本和规则匹配分数
    // 返回包含求职者评估结果、风险分析和是否愿意申请的状态更新 Map
    public Map<String, Object> apply(MatchState state) {
        // 记录求职者评估开始日志，输出简历ID和职位ID用于追踪
        log.info("[seeker_evaluate] Evaluating for seeker: resumeId={}, jobId={}",
                state.resumeId(), state.jobId());

        // 检查 AI 模型是否可用，如果为 null 则使用规则兜底逻辑
        if (chatModel == null) {
            // 记录警告日志，提示 AI 模型不可用，将使用规则兜底
            log.warn("[seeker_evaluate] AI model not available, using rule-based fallback");
            // 调用规则兜底方法，基于规则匹配分数计算简单评估
            Map<String, Object> fallback = fallbackEvaluate(state);
            // 设置阶段标识为 "SEEKER_EVALUATED_FALLBACK"，表示使用了兜底逻辑
            fallback.put(MatchState.STAGE, "SEEKER_EVALUATED_FALLBACK");
            // 返回兜底评估结果
            return fallback;
        }

        // 使用 PromptTemplate 生成求职者评估提示词
        // 传入简历文本、职位文本和三个规则匹配分数
        String prompt = PromptTemplate.seekerEvaluate(
                state.resumeText(), state.jobText(),
                state.skillMatchScore(), state.experienceScore(), state.educationScore()
        );

        try {
            // 记录 AI 调用开始时间，用于计算耗时
            long startTime = System.currentTimeMillis();
            // 调用 AI 模型生成评估，传入提示词
            String response = chatModel.generate(prompt);
            // 计算 AI 调用耗时（毫秒）
            long elapsed = System.currentTimeMillis() - startTime;
            // 记录 AI 响应接收日志，包含耗时信息
            log.info("[seeker_evaluate] AI response received in {}ms", elapsed);

            // 解析 AI 返回的响应文本，提取评估分数和风险信息
            Map<String, Object> result = parseEvaluation(response, state, elapsed);
            // 设置阶段标识为 "SEEKER_EVALUATED"，表示求职者评估阶段正常完成
            result.put(MatchState.STAGE, "SEEKER_EVALUATED");
            // 返回解析后的评估结果
            return result;
        } catch (Exception e) {
            // AI 调用失败时记录错误日志
            log.error("[seeker_evaluate] AI evaluation failed: {}", e.getMessage());
            // 调用规则兜底方法，确保流程不会因 AI 失败而中断
            Map<String, Object> fallback = fallbackEvaluate(state);
            // 设置阶段标识为 "SEEKER_EVALUATED_FALLBACK"，表示使用了兜底逻辑
            fallback.put(MatchState.STAGE, "SEEKER_EVALUATED_FALLBACK");
            // 返回兜底评估结果
            return fallback;
        }
    }

    // 解析 AI 返回的求职者评估响应
    // response AI 模型返回的文本响应，包含 JSON 格式的评估数据
    // state 当前工作流状态，用于获取已有数据
    // elapsed AI 调用耗时（毫秒）
    // 返回包含评估分数、风险摘要和是否愿意申请的状态更新 Map
    private Map<String, Object> parseEvaluation(String response, MatchState state, long elapsed) {
        // 创建 LinkedHashMap 存储解析结果，保持插入顺序
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            // 从 AI 响应文本中提取 JSON 字符串（去除可能存在的前后多余文本）
            String json = extractJson(response);
            // 使用 Jackson ObjectMapper 将 JSON 字符串解析为 JsonNode 树结构
            JsonNode node = OBJECT_MAPPER.readTree(json);

            // 从 JSON 中提取岗位匹配度分数，默认值为 0
            double jobMatch = node.path("job_match_score").asDouble(0);
            // 从 JSON 中提取薪资竞争力分数，默认值为 0
            double salary = node.path("salary_score").asDouble(0);
            // 从 JSON 中提取发展空间分数，默认值为 0
            double growth = node.path("growth_score").asDouble(0);
            // 从 JSON 中提取公司稳定性分数，默认值为 0
            double stability = node.path("stability_score").asDouble(0);
            // 从 JSON 中提取通勤/地点便利性分数，默认值为 0
            double location = node.path("location_score").asDouble(0);
            // 从 JSON 中提取优势分析文本，默认值为空字符串
            String advantage = node.path("advantage").asText("");
            // 从 JSON 中提取技能差距风险描述，默认值为空字符串
            String skillRisk = node.path("skill_risk").asText("");
            // 从 JSON 中提取薪资不匹配风险描述，默认值为空字符串
            String salaryRisk = node.path("salary_risk").asText("");
            // 从 JSON 中提取稳定性风险描述，默认值为空字符串
            String stabilityRisk = node.path("stability_risk").asText("");
            // 从 JSON 中提取适应风险描述，默认值为空字符串
            String adaptationRisk = node.path("adaptation_risk").asText("");
            // 从 JSON 中提取是否愿意申请的布尔值，默认值为 false
            boolean willApply = node.path("will_apply").asBoolean(false);
            // 从 JSON 中提取综合评价文本，默认值为空字符串
            String reason = node.path("reason").asText("");

            // 计算求职者视角的风险扣分，基于四类风险描述的严重程度
            double riskPenalty = calculateRiskPenalty(skillRisk, salaryRisk, stabilityRisk, adaptationRisk);

            // 计算求职者评估分数：各维度加权求和后减去风险扣分
            // 岗位匹配权重 30%，薪资竞争力权重 20%，发展空间权重 20%
            // 公司稳定性权重 15%，通勤便利性权重 15%
            double seekerScore = (jobMatch * 0.30 + salary * 0.20 + growth * 0.20
                    + stability * 0.15 + location * 0.15) - riskPenalty;
            // 将分数限制在 0-100 范围内，避免负分或超过满分
            seekerScore = Math.max(0, Math.min(100, seekerScore));

            // 格式化求职者评估文本，包含各维度分数、优势分析和综合评价
            // 格式示例："岗位匹配:80 薪资竞争力:70 发展空间:65 公司稳定性:75 通勤:60 | 优势:xxx | 综合:xxx"
            String evaluation = String.format(
                    "岗位匹配:%.0f 薪资竞争力:%.0f 发展空间:%.0f 公司稳定性:%.0f 通勤:%.0f | 优势:%s | 综合:%s",
                    jobMatch, salary, growth, stability, location, advantage, reason
            );

            // 格式化风险摘要文本，包含四类风险描述
            String riskSummary = String.format(
                    "技能差距:%s | 薪资风险:%s | 稳定性风险:%s | 适应风险:%s",
                    skillRisk, salaryRisk, stabilityRisk, adaptationRisk
            );

            // 将求职者评估文本存入结果 Map
            result.put(MatchState.SEEKER_EVALUATION, evaluation);
            // 将求职者风险摘要存入结果 Map
            result.put(MatchState.SEEKER_RISK, riskSummary);
            // 将是否愿意申请的判断结果存入结果 Map
            result.put(MatchState.SEEKER_WILL_APPLY, willApply);
            // 将求职者风险扣分存入结果 Map（这是第一个设置风险扣分的节点）
            result.put(MatchState.RISK_PENALTY, riskPenalty);

            // 构建 AI 调用日志，记录耗时、分数、是否愿意申请和风险扣分
            String aiLog = String.format("[seeker_evaluate] elapsed=%dms score=%.1f willApply=%s riskPenalty=%.1f",
                    elapsed, seekerScore, willApply, riskPenalty);
            // 将 AI 日志存入结果 Map（这是第一个写入 AI 日志的节点，不需要追加）
            result.put(MatchState.AI_LOG, aiLog);

        } catch (Exception e) {
            // JSON 解析失败时记录警告日志
            log.warn("[seeker_evaluate] Failed to parse AI response, using fallback: {}", e.getMessage());
            // 将兜底评估结果合并到结果 Map 中
            result.putAll(fallbackEvaluate(state));
        }

        // 返回解析结果 Map
        return result;
    }

    // 计算求职者视角的风险扣分
    // 基于四类风险描述的严重程度，分别评估后累加
    // skillRisk 技能差距风险描述文本
    // salaryRisk 薪资不匹配风险描述文本
    // stabilityRisk 稳定性风险描述文本
    // adaptationRisk 适应风险描述文本
    // 返回四类风险扣分的总和
    private double calculateRiskPenalty(String skillRisk, String salaryRisk,
                                         String stabilityRisk, String adaptationRisk) {
        // 初始化风险扣分为 0
        double penalty = 0;
        // 累加技能差距风险的扣分
        penalty += assessRiskLevel(skillRisk);
        // 累加薪资不匹配风险的扣分
        penalty += assessRiskLevel(salaryRisk);
        // 累加稳定性风险的扣分
        penalty += assessRiskLevel(stabilityRisk);
        // 累加适应风险的扣分
        penalty += assessRiskLevel(adaptationRisk);
        // 返回总风险扣分
        return penalty;
    }

    // 评估单个风险描述的严重程度并返回对应的扣分值
    // 通过关键词匹配判断风险等级：高风险5分、中风险3分、低风险1分、描述性风险2分、无风险0分
    // riskText 风险描述文本
    // 返回该风险的扣分值
    private double assessRiskLevel(String riskText) {
        // 如果风险描述为空或全为空白字符，视为无风险，返回 0 分
        if (riskText == null || riskText.isBlank()) return 0;
        // 将风险描述转换为小写，便于不区分大小写的关键词匹配
        String lower = riskText.toLowerCase();
        // 高风险关键词匹配：包含"高"、"严重"、"重大"或"high"时，扣5分
        if (lower.contains("高") || lower.contains("严重") || lower.contains("重大") || lower.contains("high")) {
            return 5.0;
        }
        // 中风险关键词匹配：包含"中"、"一定"、"可能"或"medium"时，扣3分
        if (lower.contains("中") || lower.contains("一定") || lower.contains("可能") || lower.contains("medium")) {
            return 3.0;
        }
        // 低风险关键词匹配：包含"低"、"较小"、"轻微"或"low"时，扣1分
        if (lower.contains("低") || lower.contains("较小") || lower.contains("轻微") || lower.contains("low")) {
            return 1.0;
        }
        // 描述性风险：不是明确的"无"或"暂无"，且文本长度超过2个字符时，视为中等偏低的描述性风险，扣2分
        if (!riskText.equals("无") && !riskText.equals("暂无") && riskText.length() > 2) {
            return 2.0;
        }
        // 其他情况视为无风险，返回 0 分
        return 0;
    }

    // 规则兜底评估方法，当 AI 模型不可用时使用
    // 仅基于规则匹配的三个分数（技能、经验、学历）进行简单加权计算
    // state 当前工作流状态，包含规则匹配分数
    // 返回基于规则的简单评估结果 Map
    private Map<String, Object> fallbackEvaluate(MatchState state) {
        // 创建 LinkedHashMap 存储兜底评估结果
        Map<String, Object> result = new LinkedHashMap<>();
        // 计算兜底分数：技能40% + 经验30% + 学历30%
        // 权重与 AI 评估不同，更侧重技能匹配
        double baseScore = state.skillMatchScore() * 0.40
                + state.experienceScore() * 0.30
                + state.educationScore() * 0.30;
        // 兜底申请意愿标准：综合分数 >= 50 分则愿意申请
        boolean willApply = baseScore >= 50;

        // 将兜底评估文本存入结果 Map，格式包含三个规则分数和加权综合分
        result.put(MatchState.SEEKER_EVALUATION,
                String.format("规则评估:技能%.0f+经验%.0f+学历%.0f=综合%.1f",
                        state.skillMatchScore(), state.experienceScore(),
                        state.educationScore(), baseScore));
        // 将风险摘要存入结果 Map，说明 AI 不可用，风险分析缺失
        result.put(MatchState.SEEKER_RISK, "AI不可用，仅基于规则评分，风险分析缺失");
        // 将是否愿意申请的判断结果存入结果 Map
        result.put(MatchState.SEEKER_WILL_APPLY, willApply);
        // 兜底情况下风险扣分为 0，因为没有 AI 风险分析
        result.put(MatchState.RISK_PENALTY, 0.0);
        // 写入兜底日志记录，说明 AI 模型不可用
        result.put(MatchState.AI_LOG, "[seeker_evaluate] fallback: AI model unavailable");
        // 返回兜底评估结果
        return result;
    }

    // 从 AI 响应文本中提取 JSON 字符串
    // AI 返回的响应可能包含额外的文本说明，此方法提取第一个 { 到最后一个 } 之间的内容
    // text AI 模型返回的完整响应文本
    // 返回提取出的 JSON 字符串，如果找不到则返回原始文本
    private String extractJson(String text) {
        // 查找第一个左花括号的位置
        int start = text.indexOf('{');
        // 查找最后一个右花括号的位置
        int end = text.lastIndexOf('}');
        // 如果找到了左右花括号，且左花括号在右花括号之前
        if (start >= 0 && end > start) {
            // 截取两个花括号之间的内容（包含花括号本身）
            return text.substring(start, end + 1);
        }
        // 如果找不到有效的 JSON 边界，返回原始文本
        return text;
    }
}
