// 招聘方筛选节点，从招聘方角度评估候选人是否适合该岗位
// 该节点是 LangGraph4j 工作流中的第三个处理节点
// 通过 AI 模型对候选人进行多维度评估，包括技能匹配、经验匹配、潜力、文化适配和性价比
// 同时分析四类风险：技能深度风险、经验真实性风险、稳定性风险、文化适配风险
package org.example.atoa.matchengine;

// Jackson 库的 JsonNode 类，用于解析 AI 返回的 JSON 格式响应
import com.fasterxml.jackson.databind.JsonNode;
// Jackson 库的 ObjectMapper 类，用于将 JSON 字符串解析为 JsonNode 树结构
import com.fasterxml.jackson.databind.ObjectMapper;
// LangChain4j 的聊天语言模型接口，用于调用 AI 生成筛选评估
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok 提供的日志注解，自动生成 log 对象
import lombok.extern.slf4j.Slf4j;

// LinkedHashMap 类，保持插入顺序的 Map 实现，用于存储状态更新数据
import java.util.LinkedHashMap;
// Map 接口，用于定义键值对数据结构的通用类型
import java.util.Map;

// 使用 Lombok 的 @Slf4j 注解自动生成日志记录器
@Slf4j
// 招聘方筛选节点类，实现从招聘方视角对候选人进行 AI 评估和风险分析
public class RecruiterScreenNode {

    // Jackson ObjectMapper 静态实例，用于解析 AI 返回的 JSON 响应
    // 声明为 static final 因为 ObjectMapper 是线程安全的，全局共享一个实例即可
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    // LangChain4j 聊天语言模型实例，用于调用 AI 生成筛选评估
    private final ChatLanguageModel chatModel;

    // 构造函数，注入 AI 聊天模型
    // chatModel AI 聊天模型实例，可能为 null（当 AI 未配置时）
    public RecruiterScreenNode(ChatLanguageModel chatModel) {
        // 将传入的 AI 模型实例赋值给成员变量
        this.chatModel = chatModel;
    }

    // 节点的核心执行方法，被 LangGraph4j 工作流调用
    // state 当前的工作流状态，包含简历文本、职位文本和规则匹配分数
    // 返回包含招聘方评估结果、风险分析和是否推荐入围的状态更新 Map
    public Map<String, Object> apply(MatchState state) {
        // 记录招聘方筛选开始日志，输出简历ID和职位ID用于追踪
        log.info("[recruiter_screen] Screening for recruiter: resumeId={}, jobId={}",
                state.resumeId(), state.jobId());

        // 检查 AI 模型是否可用，如果为 null 则使用规则兜底逻辑
        if (chatModel == null) {
            // 记录警告日志，提示 AI 模型不可用，将使用规则兜底
            log.warn("[recruiter_screen] AI model not available, using rule-based fallback");
            // 调用规则兜底方法，基于规则匹配分数计算简单评估
            Map<String, Object> fallback = fallbackScreen(state);
            // 设置阶段标识为 "RECRUITER_SCREENED_FALLBACK"，表示使用了兜底逻辑
            fallback.put(MatchState.STAGE, "RECRUITER_SCREENED_FALLBACK");
            // 返回兜底评估结果
            return fallback;
        }

        // 使用 PromptTemplate 生成招聘方筛选提示词
        // 传入简历文本、职位文本和三个规则匹配分数
        String prompt = PromptTemplate.recruiterScreen(
                state.resumeText(), state.jobText(),
                state.skillMatchScore(), state.experienceScore(), state.educationScore()
        );

        try {
            // 记录 AI 调用开始时间，用于计算耗时
            long startTime = System.currentTimeMillis();
            // 调用 AI 模型生成筛选评估，传入提示词
            String response = chatModel.generate(prompt);
            // 计算 AI 调用耗时（毫秒）
            long elapsed = System.currentTimeMillis() - startTime;
            // 记录 AI 响应接收日志，包含耗时信息
            log.info("[recruiter_screen] AI response received in {}ms", elapsed);

            // 解析 AI 返回的响应文本，提取评估分数和风险信息
            Map<String, Object> result = parseScreening(response, state, elapsed);
            // 设置阶段标识为 "RECRUITER_SCREENED"，表示招聘方筛选阶段正常完成
            result.put(MatchState.STAGE, "RECRUITER_SCREENED");
            // 返回解析后的评估结果
            return result;
        } catch (Exception e) {
            // AI 调用失败时记录错误日志
            log.error("[recruiter_screen] AI screening failed: {}", e.getMessage());
            // 调用规则兜底方法，确保流程不会因 AI 失败而中断
            Map<String, Object> fallback = fallbackScreen(state);
            // 设置阶段标识为 "RECRUITER_SCREENED_FALLBACK"，表示使用了兜底逻辑
            fallback.put(MatchState.STAGE, "RECRUITER_SCREENED_FALLBACK");
            // 返回兜底评估结果
            return fallback;
        }
    }

    // 解析 AI 返回的筛选评估响应
    // response AI 模型返回的文本响应，包含 JSON 格式的评估数据
    // state 当前工作流状态，用于获取已有的风险扣分
    // elapsed AI 调用耗时（毫秒）
    // 返回包含评估分数、风险摘要和是否入围的状态更新 Map
    private Map<String, Object> parseScreening(String response, MatchState state, long elapsed) {
        // 创建 LinkedHashMap 存储解析结果，保持插入顺序
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            // 从 AI 响应文本中提取 JSON 字符串（去除可能存在的前后多余文本）
            String json = extractJson(response);
            // 使用 Jackson ObjectMapper 将 JSON 字符串解析为 JsonNode 树结构
            JsonNode node = OBJECT_MAPPER.readTree(json);

            // 从 JSON 中提取技能匹配度分数，默认值为 0
            double skillMatch = node.path("skill_match_score").asDouble(0);
            // 从 JSON 中提取经验匹配度分数，默认值为 0
            double experience = node.path("experience_score").asDouble(0);
            // 从 JSON 中提取潜力评估分数，默认值为 0
            double potential = node.path("potential_score").asDouble(0);
            // 从 JSON 中提取文化适配分数，默认值为 0
            double culture = node.path("culture_score").asDouble(0);
            // 从 JSON 中提取性价比分数，默认值为 0
            double cost = node.path("cost_score").asDouble(0);
            // 从 JSON 中提取优势分析文本，默认值为空字符串
            String advantage = node.path("advantage").asText("");
            // 从 JSON 中提取技能深度风险描述，默认值为空字符串
            String skillDepthRisk = node.path("skill_depth_risk").asText("");
            // 从 JSON 中提取经验真实性风险描述，默认值为空字符串
            String experienceRisk = node.path("experience_risk").asText("");
            // 从 JSON 中提取稳定性风险描述，默认值为空字符串
            String stabilityRisk = node.path("stability_risk").asText("");
            // 从 JSON 中提取文化适配风险描述，默认值为空字符串
            String cultureRisk = node.path("culture_risk").asText("");
            // 从 JSON 中提取是否推荐入围的布尔值，默认值为 false
            boolean shortlisted = node.path("shortlisted").asBoolean(false);
            // 从 JSON 中提取综合评价文本，默认值为空字符串
            String reason = node.path("reason").asText("");

            // 计算招聘方视角的风险扣分，基于四类风险描述的严重程度
            double recruiterRiskPenalty = calculateRecruiterRiskPenalty(
                    skillDepthRisk, experienceRisk, stabilityRisk, cultureRisk);

            // 获取之前节点（如求职者评估）已经累计的风险扣分
            double existingPenalty = state.riskPenalty();
            // 计算总风险扣分 = 已有扣分 + 招聘方新增扣分
            double totalPenalty = existingPenalty + recruiterRiskPenalty;

            // 计算招聘方评估分数：各维度加权求和后减去招聘方风险扣分
            // 技能匹配权重 30%，经验匹配权重 25%，潜力权重 20%，文化适配权重 15%，性价比权重 10%
            double recruiterScore = (skillMatch * 0.30 + experience * 0.25
                    + potential * 0.20 + culture * 0.15 + cost * 0.10) - recruiterRiskPenalty;
            // 将分数限制在 0-100 范围内，避免负分或超过满分
            recruiterScore = Math.max(0, Math.min(100, recruiterScore));

            // 格式化招聘方评估文本，包含各维度分数、优势分析和综合评价
            // 格式示例："技能匹配:80 经验匹配:70 潜力:65 文化适配:75 性价比:60 | 优势:xxx | 综合:xxx"
            String evaluation = String.format(
                    "技能匹配:%.0f 经验匹配:%.0f 潜力:%.0f 文化适配:%.0f 性价比:%.0f | 优势:%s | 综合:%s",
                    skillMatch, experience, potential, culture, cost, advantage, reason
            );

            // 格式化风险摘要文本，包含四类风险描述
            String riskSummary = String.format(
                    "技能深度风险:%s | 经验真实性风险:%s | 稳定性风险:%s | 文化适配风险:%s",
                    skillDepthRisk, experienceRisk, stabilityRisk, cultureRisk
            );

            // 将招聘方评估文本存入结果 Map
            result.put(MatchState.RECRUITER_EVALUATION, evaluation);
            // 将招聘方风险摘要存入结果 Map
            result.put(MatchState.RECRUITER_RISK, riskSummary);
            // 将是否推荐入围的判断结果存入结果 Map
            result.put(MatchState.RECRUITER_SHORTLISTED, shortlisted);
            // 将累计的总风险扣分存入结果 Map（覆盖之前的值）
            result.put(MatchState.RISK_PENALTY, totalPenalty);

            // 构建并追加 AI 调用日志，记录耗时、分数、是否入围和风险扣分
            String aiLog = String.format("[recruiter_screen] elapsed=%dms score=%.1f shortlisted=%s riskPenalty=%.1f(total=%.1f)",
                    elapsed, recruiterScore, shortlisted, recruiterRiskPenalty, totalPenalty);
            // 将 AI 日志追加到已有的日志记录中
            result.put(MatchState.AI_LOG, state.aiLog() + "\n" + aiLog);

        } catch (Exception e) {
            // JSON 解析失败时记录警告日志
            log.warn("[recruiter_screen] Failed to parse AI response, using fallback: {}", e.getMessage());
            // 将兜底评估结果合并到结果 Map 中
            result.putAll(fallbackScreen(state));
        }

        // 返回解析结果 Map
        return result;
    }

    // 计算招聘方视角的风险扣分
    // 基于四类风险描述的严重程度，分别评估后累加
    // skillDepthRisk 技能深度风险描述文本
    // experienceRisk 经验真实性风险描述文本
    // stabilityRisk 稳定性风险描述文本
    // cultureRisk 文化适配风险描述文本
    // 返回四类风险扣分的总和
    private double calculateRecruiterRiskPenalty(String skillDepthRisk, String experienceRisk,
                                                  String stabilityRisk, String cultureRisk) {
        // 初始化风险扣分为 0
        double penalty = 0;
        // 累加技能深度风险的扣分
        penalty += assessRiskLevel(skillDepthRisk);
        // 累加经验真实性风险的扣分
        penalty += assessRiskLevel(experienceRisk);
        // 累加稳定性风险的扣分
        penalty += assessRiskLevel(stabilityRisk);
        // 累加文化适配风险的扣分
        penalty += assessRiskLevel(cultureRisk);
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

    // 规则兜底筛选方法，当 AI 模型不可用时使用
    // 仅基于规则匹配的三个分数（技能、经验、学历）进行简单加权计算
    // state 当前工作流状态，包含规则匹配分数
    // 返回基于规则的简单评估结果 Map
    private Map<String, Object> fallbackScreen(MatchState state) {
        // 创建 LinkedHashMap 存储兜底评估结果
        Map<String, Object> result = new LinkedHashMap<>();
        // 计算兜底分数：技能40% + 经验35% + 学历25%
        // 权重与 AI 评估不同，更侧重技能和经验
        double baseScore = state.skillMatchScore() * 0.40
                + state.experienceScore() * 0.35
                + state.educationScore() * 0.25;
        // 兜底入围标准：综合分数 >= 55 分则推荐入围
        boolean shortlisted = baseScore >= 55;

        // 将兜底评估文本存入结果 Map，格式包含三个规则分数和加权综合分
        result.put(MatchState.RECRUITER_EVALUATION,
                String.format("规则筛选:技能%.0f+经验%.0f+学历%.0f=综合%.1f",
                        state.skillMatchScore(), state.experienceScore(),
                        state.educationScore(), baseScore));
        // 将风险摘要存入结果 Map，说明 AI 不可用，风险分析缺失
        result.put(MatchState.RECRUITER_RISK, "AI不可用，仅基于规则评分，风险分析缺失");
        // 将是否入围的判断结果存入结果 Map
        result.put(MatchState.RECRUITER_SHORTLISTED, shortlisted);
        // 追加兜底日志记录，说明 AI 模型不可用
        result.put(MatchState.AI_LOG, state.aiLog() + "\n[recruiter_screen] fallback: AI model unavailable");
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
