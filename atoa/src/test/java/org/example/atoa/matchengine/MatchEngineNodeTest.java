package org.example.atoa.matchengine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MatchEngineNodeTest {

    private Map<String, Object> baseInitData;

    @BeforeEach
    void setUp() {
        baseInitData = new java.util.HashMap<>();
        baseInitData.put(MatchState.RESUME_ID, 1L);
        baseInitData.put(MatchState.JOB_ID, 1L);
        baseInitData.put(MatchState.RESUME_TEXT, "姓名:张三\n学历:本科\n技能:Java,Spring,MySQL\n工作年限:5年\n期望薪资:15k-20k");
        baseInitData.put(MatchState.JOB_TEXT, "职位:Java开发工程师\n公司:XX科技\n薪资范围:12k-18k\n技能要求:Java,Spring,MySQL\n经验要求:3年以上");
        baseInitData.put(MatchState.STAGE, "RULE_MATCHED");
        baseInitData.put(MatchState.SKILL_MATCH_SCORE, 75.0);
        baseInitData.put(MatchState.EXPERIENCE_SCORE, 80.0);
        baseInitData.put(MatchState.EDUCATION_SCORE, 70.0);
    }

    private MatchState createTestState() {
        return new MatchState(baseInitData);
    }

    @Test
    @DisplayName("SeekerEvaluateNode - AI不可用时使用规则降级")
    void seekerEvaluate_fallbackWhenNoAi() {
        SeekerEvaluateNode node = new SeekerEvaluateNode(null);
        MatchState state = createTestState();

        Map<String, Object> result = node.apply(state);

        assertNotNull(result);
        assertEquals("SEEKER_EVALUATED_FALLBACK", result.get(MatchState.STAGE));
        assertNotNull(result.get(MatchState.SEEKER_EVALUATION));
        assertEquals("AI不可用，仅基于规则评分，风险分析缺失", result.get(MatchState.SEEKER_RISK));
        assertNotNull(result.get(MatchState.SEEKER_WILL_APPLY));
        assertEquals(0.0, result.get(MatchState.RISK_PENALTY));
    }

    @Test
    @DisplayName("RecruiterScreenNode - AI不可用时使用规则降级")
    void recruiterScreen_fallbackWhenNoAi() {
        RecruiterScreenNode node = new RecruiterScreenNode(null);
        MatchState state = createTestState();

        Map<String, Object> result = node.apply(state);

        assertNotNull(result);
        assertEquals("RECRUITER_SCREENED_FALLBACK", result.get(MatchState.STAGE));
        assertNotNull(result.get(MatchState.RECRUITER_EVALUATION));
        assertEquals("AI不可用，仅基于规则评分，风险分析缺失", result.get(MatchState.RECRUITER_RISK));
        assertNotNull(result.get(MatchState.RECRUITER_SHORTLISTED));
    }

    @Test
    @DisplayName("AiConversationNode - AI不可用时跳过对话")
    void aiConversation_skipWhenNoAi() {
        AiConversationNode node = new AiConversationNode(null);
        MatchState state = createTestState();

        Map<String, Object> result = node.apply(state);

        assertNotNull(result);
        assertEquals("CONVERSATION_SKIPPED", result.get(MatchState.STAGE));
        assertEquals("AI模型不可用，跳过对话", result.get(MatchState.CONVERSATION_LOG));
    }

    @Test
    @DisplayName("MatchReportNode - AI不可用时生成规则报告")
    void matchReport_fallbackWhenNoAi() {
        MatchReportNode node = new MatchReportNode(null);
        MatchState state = createTestState();

        Map<String, Object> result = node.apply(state);

        assertNotNull(result);
        assertEquals("COMPLETED", result.get(MatchState.STAGE));
        assertNotNull(result.get(MatchState.MATCH_REPORT));
        assertNotNull(result.get(MatchState.MATCH_RESULT));
        String report = (String) result.get(MatchState.MATCH_REPORT);
        assertTrue(report.contains("匹配报告"));
        assertTrue(report.contains("风险扣分"));
    }

    @Test
    @DisplayName("MatchState - 新增字段访问器正常工作")
    void matchState_newAccessorsWork() {
        Map<String, Object> data = new java.util.HashMap<>(baseInitData);
        data.put(MatchState.SEEKER_EVALUATION, "测试评估");
        data.put(MatchState.SEEKER_RISK, "测试风险");
        data.put(MatchState.SEEKER_WILL_APPLY, true);
        data.put(MatchState.RECRUITER_EVALUATION, "测试筛选");
        data.put(MatchState.RECRUITER_RISK, "测试筛选风险");
        data.put(MatchState.RECRUITER_SHORTLISTED, true);
        data.put(MatchState.CONVERSATION_LOG, "对话记录");
        data.put(MatchState.CONVERSATION_SUMMARY, "对话摘要");
        data.put(MatchState.MATCH_REPORT, "匹配报告");
        data.put(MatchState.AI_LOG, "AI日志");
        data.put(MatchState.RISK_PENALTY, 5.0);

        MatchState state = new MatchState(data);

        assertEquals("测试评估", state.seekerEvaluation());
        assertEquals("测试风险", state.seekerRisk());
        assertTrue(state.seekerWillApply());
        assertEquals("测试筛选", state.recruiterEvaluation());
        assertEquals("测试筛选风险", state.recruiterRisk());
        assertTrue(state.recruiterShortlisted());
        assertEquals("对话记录", state.conversationLog());
        assertEquals("对话摘要", state.conversationSummary());
        assertEquals("匹配报告", state.matchReport());
        assertEquals("AI日志", state.aiLog());
        assertEquals(5.0, state.riskPenalty());
    }

    @Test
    @DisplayName("MatchState - 默认值正确")
    void matchState_defaultValues() {
        MatchState state = createTestState();

        assertEquals("", state.seekerEvaluation());
        assertEquals("", state.seekerRisk());
        assertFalse(state.seekerWillApply());
        assertEquals("", state.recruiterEvaluation());
        assertEquals("", state.recruiterRisk());
        assertFalse(state.recruiterShortlisted());
        assertEquals("", state.conversationLog());
        assertEquals("", state.conversationSummary());
        assertEquals("", state.matchReport());
        assertEquals("", state.aiLog());
        assertEquals(0.0, state.riskPenalty());
    }

    @Test
    @DisplayName("SkillMatcher - 基本技能匹配计算")
    void skillMatcher_calculateBasic() {
        double score = SkillMatcher.calculate("Java, Spring, MySQL", "Java, Spring, MySQL");
        assertEquals(100.0, score, 0.1);
    }

    @Test
    @DisplayName("SkillMatcher - 空输入处理")
    void skillMatcher_emptyInput() {
        assertEquals(0.0, SkillMatcher.calculate(null, "Java"));
        assertEquals(50.0, SkillMatcher.calculate("Java", null));
        assertEquals(0.0, SkillMatcher.calculate("", "Java"));
    }

    @Test
    @DisplayName("EducationMatcher - 学历匹配计算")
    void educationMatcher_calculate() {
        double score = EducationMatcher.calculate("学历: 本科", "学历要求: 本科及以上");
        assertTrue(score > 0);
    }

    @Test
    @DisplayName("AiRateLimiter - 限流功能")
    void aiRateLimiter_rateLimit() {
        AiRateLimiter limiter = new AiRateLimiter(3);
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire());
        assertFalse(limiter.tryAcquire());
    }

    @Test
    @DisplayName("AiCallLogger - 日志记录")
    void aiCallLogger_logAndStats() {
        AiCallLogger logger = new AiCallLogger();
        logger.log("test_node", "prompt", "response", 100, true);
        logger.log("test_node", "prompt", "failed", 50, false);

        assertEquals(2, logger.getTotalCalls());
        assertEquals(1, logger.getFailedCalls());
        assertEquals(75.0, logger.getAverageElapsedMs(), 0.1);
    }

    @Test
    @DisplayName("PromptTemplate - 求职者评估Prompt生成")
    void promptTemplate_seekerEvaluate() {
        String prompt = PromptTemplate.seekerEvaluate("简历", "职位", 80, 70, 60);
        assertTrue(prompt.contains("求职者"));
        assertTrue(prompt.contains("风险"));
        assertTrue(prompt.contains("80.0"));
    }

    @Test
    @DisplayName("PromptTemplate - 招聘者筛选Prompt生成")
    void promptTemplate_recruiterScreen() {
        String prompt = PromptTemplate.recruiterScreen("简历", "职位", 80, 70, 60);
        assertTrue(prompt.contains("招聘方"));
        assertTrue(prompt.contains("风险"));
    }

    @Test
    @DisplayName("PromptTemplate - 对话Prompt生成")
    void promptTemplate_conversation() {
        String seekerPrompt = PromptTemplate.seekerConversation("简历", "职位", "", "你好");
        assertTrue(seekerPrompt.contains("求职者"));
        assertTrue(seekerPrompt.contains("加班"));

        String recruiterPrompt = PromptTemplate.recruiterConversation("简历", "职位", "", "你好");
        assertTrue(recruiterPrompt.contains("招聘方"));
        assertTrue(recruiterPrompt.contains("短板"));
    }

    @Test
    @DisplayName("PromptTemplate - 匹配报告Prompt生成")
    void promptTemplate_matchReport() {
        String prompt = PromptTemplate.matchReport("简历", "职位", 80, 70, 60, 75,
                "评估", "风险", "筛选", "筛选风险", "摘要", 5.0);
        assertTrue(prompt.contains("匹配报告"));
        assertTrue(prompt.contains("风险分析"));
        assertTrue(prompt.contains("5.0"));
    }
}
