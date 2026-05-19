// 匹配工作流定义类，基于 LangGraph4j 构建有状态的 AI 匹配流程图
// 该类定义了完整的匹配流程：规则匹配 → 求职者评估 → 招聘方筛选 → AI对话 → 分数聚合 → 报告生成
package org.example.atoa.matchengine;

// LangChain4j 的聊天语言模型接口，用于调用大语言模型生成文本
import dev.langchain4j.model.chat.ChatLanguageModel;
// Lombok 提供的日志注解，自动生成 log 对象，用于输出日志信息
import lombok.extern.slf4j.Slf4j;
// LangGraph4j 编译后的状态图，代表一个可执行的工作流
import org.bsc.langgraph4j.CompiledGraph;
// LangGraph4j 的状态图构建器，用于定义工作流的节点和边
import org.bsc.langgraph4j.StateGraph;
// Spring 的自动注入注解，用于将容器中的 Bean 注入到当前字段
import org.springframework.beans.factory.annotation.Autowired;
// Spring 的组件注解，将当前类标记为 Spring 管理的组件，自动注册到容器中
import org.springframework.stereotype.Component;

// Java 的 Map 接口，用于存储键值对形式的工作流状态更新数据
import java.util.Map;

// LangGraph4j 工作流结束节点标识，表示流程执行完毕
import static org.bsc.langgraph4j.StateGraph.END;
// LangGraph4j 工作流起始节点标识，表示流程的入口
import static org.bsc.langgraph4j.StateGraph.START;
// LangGraph4j 的异步节点动作包装器，将同步节点方法包装为异步执行
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

// 使用 Lombok 的 @Slf4j 注解自动生成日志记录器
@Slf4j
// 使用 Spring 的 @Component 注解将该类注册为 Spring Bean
@Component
// 匹配工作流类，负责构建和定义 AI 匹配的完整流程图
public class MatchWorkflow {

    // 自动注入 ChatLanguageModel，required = false 表示该依赖可选
    // 当 AI 模型未配置时不会导致启动失败，各节点会使用规则兜底逻辑
    @Autowired(required = false)
    private ChatLanguageModel chatModel;

    // 无参构造函数，Spring 容器实例化时调用
    public MatchWorkflow() {}

    // 构建匹配工作流的状态图，定义所有节点和节点之间的执行顺序
    // 返回编译后的状态图对象，可被 MatchService 调用执行
    // throws Exception 如果状态图构建过程中出现配置错误则抛出异常
    public CompiledGraph<MatchState> buildGraph() throws Exception {
        // 创建求职者评估节点实例，传入 AI 模型用于生成求职者视角的评估
        SeekerEvaluateNode seekerNode = new SeekerEvaluateNode(chatModel);
        // 创建招聘方筛选节点实例，传入 AI 模型用于生成招聘方视角的筛选
        RecruiterScreenNode recruiterNode = new RecruiterScreenNode(chatModel);
        // 创建 AI 对话节点实例，传入 AI 模型用于模拟求职者和招聘方的多轮对话
        AiConversationNode conversationNode = new AiConversationNode(chatModel);
        // 创建匹配报告节点实例，传入 AI 模型用于生成最终的匹配报告
        MatchReportNode reportNode = new MatchReportNode(chatModel);

        // 使用 StateGraph 构建器创建状态图
        // MatchState.SCHEMA 定义了状态的数据结构（键类型和默认值）
        // MatchState::new 是状态对象的工厂方法，用于创建新的状态实例
        return new StateGraph<>(MatchState.SCHEMA, MatchState::new)
                // 添加"规则匹配"节点，使用当前类的 ruleMatchNode 方法作为节点逻辑
                // node_async 将该方法包装为异步执行，提高并发性能
                .addNode("rule_match", node_async(this::ruleMatchNode))
                // 添加"求职者评估"节点，使用 SeekerEvaluateNode 的 apply 方法
                .addNode("seeker_evaluate", node_async(seekerNode::apply))
                // 添加"招聘方筛选"节点，使用 RecruiterScreenNode 的 apply 方法
                .addNode("recruiter_screen", node_async(recruiterNode::apply))
                // 添加"AI对话"节点，使用 AiConversationNode 的 apply 方法
                .addNode("ai_conversation", node_async(conversationNode::apply))
                // 添加"分数聚合"节点，使用当前类的 scoreAggregationNode 方法
                .addNode("score_aggregation", node_async(this::scoreAggregationNode))
                // 添加"匹配报告"节点，使用 MatchReportNode 的 apply 方法
                .addNode("match_report", node_async(reportNode::apply))
                // 定义起始边：工作流从 START 节点开始，首先进入 rule_match 节点
                .addEdge(START, "rule_match")
                // 定义边：规则匹配完成后，进入求职者评估节点
                .addEdge("rule_match", "seeker_evaluate")
                // 定义边：求职者评估完成后，进入招聘方筛选节点
                .addEdge("seeker_evaluate", "recruiter_screen")
                // 定义边：招聘方筛选完成后，进入AI对话节点
                .addEdge("recruiter_screen", "ai_conversation")
                // 定义边：AI对话完成后，进入分数聚合节点
                .addEdge("ai_conversation", "score_aggregation")
                // 定义边：分数聚合完成后，进入匹配报告生成节点
                .addEdge("score_aggregation", "match_report")
                // 定义结束边：报告生成后，工作流到达 END 节点，流程结束
                .addEdge("match_report", END)
                // 编译状态图，生成可执行的 CompiledGraph 对象
                .compile();
    }

    // 规则匹配节点：使用纯算法（不依赖AI）计算技能、经验、学历的匹配分数
    // state 当前的工作流状态，包含简历文本和职位文本等信息
    // 返回包含阶段标识和三个匹配分数的状态更新 Map
    private Map<String, Object> ruleMatchNode(MatchState state) {
        // 记录规则匹配开始日志，输出简历ID和职位ID用于追踪
        log.info("[rule_match] Resume={}, Job={}", state.resumeId(), state.jobId());

        // 调用 SkillMatcher 计算技能匹配分数（0-100），传入简历文本和职位文本
        double skillScore = SkillMatcher.calculate(state.resumeText(), state.jobText());
        // 调用 ExperienceMatcher 计算经验匹配分数（0-100），当前简历经验部分传null，仅基于职位文本
        double expScore = ExperienceMatcher.calculate(null, state.jobText());
        // 调用 EducationMatcher 计算学历匹配分数（0-100），传入简历文本和职位文本
        double eduScore = EducationMatcher.calculate(state.resumeText(), state.jobText());

        // 记录三个维度的匹配分数，便于调试和监控
        log.info("[rule_match] skill={}, exp={}, edu={}", skillScore, expScore, eduScore);

        // 返回状态更新 Map，包含阶段标识和三个匹配分数
        // STAGE 更新为 "RULE_MATCHED" 表示规则匹配阶段已完成
        // 三个分数将作为后续 AI 评估节点的参考输入
        return Map.of(
                MatchState.STAGE, "RULE_MATCHED",
                MatchState.SKILL_MATCH_SCORE, skillScore,
                MatchState.EXPERIENCE_SCORE, expScore,
                MatchState.EDUCATION_SCORE, eduScore
        );
    }

    // 分数聚合节点：将规则匹配分数、求职者评估分数、招聘方评估分数加权汇总为最终匹配分数
    // state 当前的工作流状态，包含各维度的匹配分数和风险扣分
    // 返回包含阶段标识和最终综合分数的状态更新 Map
    private Map<String, Object> scoreAggregationNode(MatchState state) {
        // 记录分数聚合开始日志
        log.info("[score_aggregation] Calculating final score...");

        // 技能匹配权重 35%，技能是岗位匹配最核心的维度
        double skillWeight = 0.35;
        // 经验匹配权重 25%，经验是仅次于技能的重要维度
        double expWeight = 0.25;
        // 学历匹配权重 15%，学历作为基础门槛参考
        double eduWeight = 0.15;
        // 求职者评估权重 12%，反映求职者对岗位的主观意向
        double seekerWeight = 0.12;
        // 招聘方评估权重 13%，反映招聘方对候选人的认可度
        double recruiterWeight = 0.13;

        // 从求职者评估文本中解析出数值分数，如果解析失败则默认50分
        double seekerBase = parseEvaluationScore(state.seekerEvaluation());
        // 从招聘方评估文本中解析出数值分数，如果解析失败则默认50分
        double recruiterBase = parseEvaluationScore(state.recruiterEvaluation());

        // 计算加权总分：各维度分数乘以对应权重后求和，再减去风险扣分
        // 风险扣分由求职者和招聘方的风险评估累计产生
        double overallScore = state.skillMatchScore() * skillWeight
                + state.experienceScore() * expWeight
                + state.educationScore() * eduWeight
                + seekerBase * seekerWeight
                + recruiterBase * recruiterWeight
                - state.riskPenalty();

        // 将最终分数限制在 0-100 范围内，并保留一位小数
        // Math.round(overallScore * 10.0) / 10.0 实现四舍五入保留一位小数
        overallScore = Math.max(0, Math.min(100, Math.round(overallScore * 10.0) / 10.0));

        // 记录最终分数和风险扣分，便于调试和监控
        log.info("[score_aggregation] Final: score={}, riskPenalty={}", overallScore, state.riskPenalty());

        // 返回状态更新 Map，包含阶段标识和最终综合分数
        // STAGE 更新为 "SCORE_AGGREGATED" 表示分数聚合阶段已完成
        return Map.of(
                MatchState.STAGE, "SCORE_AGGREGATED",
                MatchState.OVERALL_SCORE, overallScore
        );
    }

    // 从评估文本中解析数值分数
    // 评估文本格式示例："岗位匹配:80 薪资竞争力:70 ... | 优势:xxx | 综合:75"
    // 该方法通过查找"综合:"关键字来提取最后的综合评分
    // evaluation 评估文本字符串
    // 返回解析出的分数值，解析失败时返回默认值 50.0
    private double parseEvaluationScore(String evaluation) {
        // 如果评估文本为空或全为空白字符，返回默认分数 50.0
        if (evaluation == null || evaluation.isBlank()) return 50.0;
        try {
            // 以"综合:"为分隔符拆分评估文本
            String[] parts = evaluation.split("综合:");
            // 如果找到了"综合:"关键字（parts.length > 1 说明至少有一个匹配）
            if (parts.length > 1) {
                // 取最后一个"综合:"之后的内容
                String lastPart = parts[parts.length - 1].trim();
                // 用非数字非小数点的字符拆分，提取第一个数字
                String[] tokens = lastPart.split("[^0-9.]");
                // 遍历拆分后的 token，找到第一个非空的数字字符串
                for (String token : tokens) {
                    if (!token.isEmpty()) {
                        // 将数字字符串解析为 double 并返回
                        return Double.parseDouble(token);
                    }
                }
            }
        } catch (Exception e) {
            // 解析失败时记录调试日志，不影响流程继续执行
            log.debug("[score_aggregation] Failed to parse evaluation score: {}", e.getMessage());
        }
        // 所有解析尝试均失败，返回默认分数 50.0
        return 50.0;
    }
}
