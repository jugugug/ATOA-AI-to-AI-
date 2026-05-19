// 匹配状态：LangGraph4j工作流的状态容器，存储匹配过程中所有中间数据和最终结果
// 继承自AgentState，通过Key-Value方式存储状态数据
// 每个工作流节点通过读取和更新MatchState来传递数据
package org.example.atoa.matchengine;

// LangGraph4j Agent状态基类，提供Key-Value存储和类型安全访问
import org.bsc.langgraph4j.state.AgentState;
// LangGraph4j Channel接口，定义状态通道的行为
import org.bsc.langgraph4j.state.Channel;
// LangGraph4j Channel工厂类，提供不同类型的通道实现
import org.bsc.langgraph4j.state.Channels;

import java.util.*;

// 匹配状态类：继承AgentState，定义所有状态键和类型安全访问方法
// 每个状态键对应一个Channel，Channel定义了默认值和更新策略
public class MatchState extends AgentState {

    // ========== 状态键常量 ==========
    // 使用常量而非字符串字面量，避免拼写错误

    // 简历ID，标识被匹配的简历
    public static final String RESUME_ID = "resumeId";
    // 岗位ID，标识被匹配的岗位
    public static final String JOB_ID = "jobId";
    // 简历文本，格式化后的简历内容（供AI分析）
    public static final String RESUME_TEXT = "resumeText";
    // 岗位文本，格式化后的岗位内容（供AI分析）
    public static final String JOB_TEXT = "jobText";
    // 技能匹配评分（0-100），由SkillMatcher计算
    public static final String SKILL_MATCH_SCORE = "skillMatchScore";
    // 经验匹配评分（0-100），由ExperienceMatcher计算
    public static final String EXPERIENCE_SCORE = "experienceScore";
    // 学历匹配评分（0-100），由EducationMatcher计算
    public static final String EDUCATION_SCORE = "educationScore";
    // 薪资匹配度（0-100），衡量薪资范围重叠程度
    public static final String SALARY_COMPATIBILITY = "salaryCompatibility";
    // AI分析文本，AI对匹配结果的分析说明
    public static final String AI_ANALYSIS = "aiAnalysis";
    // 风险分析文本，AI识别的潜在风险
    public static final String RISK_ANALYSIS = "riskAnalysis";
    // 综合评分（0-100），各维度加权后的总分
    public static final String OVERALL_SCORE = "overallScore";
    // 匹配结果等级（HIGHLY_MATCHED/MATCHED/PARTIALLY_MATCHED/NOT_MATCHED）
    public static final String MATCH_RESULT = "matchResult";
    // 当前工作流阶段标记
    public static final String STAGE = "stage";
    // 错误信息
    public static final String ERROR = "error";

    // 求职者评估文本，AI从求职者视角的评估
    public static final String SEEKER_EVALUATION = "seekerEvaluation";
    // 求职者风险提示
    public static final String SEEKER_RISK = "seekerRisk";
    // 求职者是否愿意申请该岗位
    public static final String SEEKER_WILL_APPLY = "seekerWillApply";
    // 招聘者评估文本，AI从招聘者视角的评估
    public static final String RECRUITER_EVALUATION = "recruiterEvaluation";
    // 招聘者风险提示
    public static final String RECRUITER_RISK = "recruiterRisk";
    // 招聘者是否初筛通过
    public static final String RECRUITER_SHORTLISTED = "recruiterShortlisted";
    // AI对话日志，求职者Agent和招聘者Agent的完整对话记录
    public static final String CONVERSATION_LOG = "conversationLog";
    // 对话摘要，AI对对话内容的总结
    public static final String CONVERSATION_SUMMARY = "conversationSummary";
    // 完整匹配报告，最终输出给用户的报告文本
    public static final String MATCH_REPORT = "matchReport";
    // AI调用日志，记录工作流中各节点的AI调用情况
    public static final String AI_LOG = "aiLog";
    // 风险扣分，从综合评分中扣除的分数
    public static final String RISK_PENALTY = "riskPenalty";

    // ========== 状态Schema定义 ==========
    // 定义每个状态键对应的Channel类型和默认值
    // Channels.base()：基础通道，新值直接覆盖旧值
    public static final Map<String, Channel<?>> SCHEMA;

    // 静态初始化块：注册所有状态键的Channel定义
    static {
        Map<String, Channel<?>> schema = new LinkedHashMap<>();
        schema.put(STAGE, Channels.base(() -> "INIT"));                    // 阶段，默认"INIT"
        schema.put(SKILL_MATCH_SCORE, Channels.base(() -> 0.0));           // 技能评分，默认0.0
        schema.put(EXPERIENCE_SCORE, Channels.base(() -> 0.0));            // 经验评分，默认0.0
        schema.put(EDUCATION_SCORE, Channels.base(() -> 0.0));             // 学历评分，默认0.0
        schema.put(SALARY_COMPATIBILITY, Channels.base(() -> 0.0));        // 薪资匹配度，默认0.0
        schema.put(OVERALL_SCORE, Channels.base(() -> 0.0));               // 综合评分，默认0.0
        schema.put(AI_ANALYSIS, Channels.base(() -> ""));                   // AI分析，默认空串
        schema.put(RISK_ANALYSIS, Channels.base(() -> ""));                 // 风险分析，默认空串
        schema.put(MATCH_RESULT, Channels.base(() -> ""));                  // 匹配结果，默认空串
        schema.put(ERROR, Channels.base(() -> ""));                         // 错误信息，默认空串
        schema.put(SEEKER_EVALUATION, Channels.base(() -> ""));             // 求职者评估，默认空串
        schema.put(SEEKER_RISK, Channels.base(() -> ""));                   // 求职者风险，默认空串
        schema.put(SEEKER_WILL_APPLY, Channels.base(() -> false));          // 求职者意愿，默认false
        schema.put(RECRUITER_EVALUATION, Channels.base(() -> ""));          // 招聘者评估，默认空串
        schema.put(RECRUITER_RISK, Channels.base(() -> ""));                // 招聘者风险，默认空串
        schema.put(RECRUITER_SHORTLISTED, Channels.base(() -> false));      // 招聘者初筛，默认false
        schema.put(CONVERSATION_LOG, Channels.base(() -> ""));              // 对话日志，默认空串
        schema.put(CONVERSATION_SUMMARY, Channels.base(() -> ""));          // 对话摘要，默认空串
        schema.put(MATCH_REPORT, Channels.base(() -> ""));                  // 匹配报告，默认空串
        schema.put(AI_LOG, Channels.base(() -> ""));                        // AI日志，默认空串
        schema.put(RISK_PENALTY, Channels.base(() -> 0.0));                // 风险扣分，默认0.0
        // 包装为不可变Map，防止运行时修改Schema
        SCHEMA = Collections.unmodifiableMap(schema);
    }

    // 构造函数：传入初始数据Map创建状态实例
    public MatchState(Map<String, Object> initData) {
        super(initData);
    }

    // ========== 类型安全的状态访问方法 ==========
    // 每个方法通过Key从AgentState中获取值，并提供类型转换和默认值

    // 获取简历ID
    public Long resumeId() {
        return this.<Long>value(RESUME_ID).orElse(null);
    }

    // 获取岗位ID
    public Long jobId() {
        return this.<Long>value(JOB_ID).orElse(null);
    }

    // 获取简历文本，默认空串
    public String resumeText() {
        return this.<String>value(RESUME_TEXT).orElse("");
    }

    // 获取岗位文本，默认空串
    public String jobText() {
        return this.<String>value(JOB_TEXT).orElse("");
    }

    // 获取当前工作流阶段，默认"INIT"
    public String stage() {
        return this.<String>value(STAGE).orElse("INIT");
    }

    // 获取技能匹配评分，默认0.0
    public Double skillMatchScore() {
        return this.<Double>value(SKILL_MATCH_SCORE).orElse(0.0);
    }

    // 获取经验匹配评分，默认0.0
    public Double experienceScore() {
        return this.<Double>value(EXPERIENCE_SCORE).orElse(0.0);
    }

    // 获取学历匹配评分，默认0.0
    public Double educationScore() {
        return this.<Double>value(EDUCATION_SCORE).orElse(0.0);
    }

    // 获取薪资匹配度，默认0.0
    public Double salaryCompatibility() {
        return this.<Double>value(SALARY_COMPATIBILITY).orElse(0.0);
    }

    // 获取综合评分，默认0.0
    public Double overallScore() {
        return this.<Double>value(OVERALL_SCORE).orElse(0.0);
    }

    // 获取AI分析文本，默认空串
    public String aiAnalysis() {
        return this.<String>value(AI_ANALYSIS).orElse("");
    }

    // 获取风险分析文本，默认空串
    public String riskAnalysis() {
        return this.<String>value(RISK_ANALYSIS).orElse("");
    }

    // 获取匹配结果等级，默认空串
    public String matchResult() {
        return this.<String>value(MATCH_RESULT).orElse("");
    }

    // 获取求职者评估文本，默认空串
    public String seekerEvaluation() {
        return this.<String>value(SEEKER_EVALUATION).orElse("");
    }

    // 获取求职者风险提示，默认空串
    public String seekerRisk() {
        return this.<String>value(SEEKER_RISK).orElse("");
    }

    // 获取求职者是否愿意申请，默认false
    public Boolean seekerWillApply() {
        return this.<Boolean>value(SEEKER_WILL_APPLY).orElse(false);
    }

    // 获取招聘者评估文本，默认空串
    public String recruiterEvaluation() {
        return this.<String>value(RECRUITER_EVALUATION).orElse("");
    }

    // 获取招聘者风险提示，默认空串
    public String recruiterRisk() {
        return this.<String>value(RECRUITER_RISK).orElse("");
    }

    // 获取招聘者是否初筛通过，默认false
    public Boolean recruiterShortlisted() {
        return this.<Boolean>value(RECRUITER_SHORTLISTED).orElse(false);
    }

    // 获取AI对话日志，默认空串
    public String conversationLog() {
        return this.<String>value(CONVERSATION_LOG).orElse("");
    }

    // 获取对话摘要，默认空串
    public String conversationSummary() {
        return this.<String>value(CONVERSATION_SUMMARY).orElse("");
    }

    // 获取完整匹配报告，默认空串
    public String matchReport() {
        return this.<String>value(MATCH_REPORT).orElse("");
    }

    // 获取AI调用日志，默认空串
    public String aiLog() {
        return this.<String>value(AI_LOG).orElse("");
    }

    // 获取风险扣分，默认0.0
    public Double riskPenalty() {
        return this.<Double>value(RISK_PENALTY).orElse(0.0);
    }
}
