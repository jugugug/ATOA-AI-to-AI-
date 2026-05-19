// 提示词模板类，定义了 AI 匹配流程中所有与 AI 交互的提示词
// 该类使用 Java 文本块（Text Block）语法构建结构化的提示词模板
// 所有方法均为静态方法，通过 String.formatted() 方法填充动态参数
package org.example.atoa.matchengine;

// 提示词模板工具类，使用 final 修饰防止被继承，私有构造函数防止被实例化
// 该类集中管理所有 AI 提示词，便于维护和修改提示词内容
public final class PromptTemplate {

    // 私有构造函数，防止外部通过 new 关键字创建实例
    // 该类只提供静态方法，不需要创建对象即可使用
    private PromptTemplate() {}

    // 生成求职者评估提示词，让 AI 从求职者角度评估岗位是否适合
    // resumeText 求职者的简历文本内容
    // jobText 职位的详细信息文本
    // skillScore 规则匹配计算出的技能匹配分数（0-100）
    // expScore 规则匹配计算出的经验匹配分数（0-100）
    // eduScore 规则匹配计算出的学历匹配分数（0-100）
    // 返回完整的提示词字符串，包含简历、职位、规则评分和评估要求
    public static String seekerEvaluate(String resumeText, String jobText,
                                         double skillScore, double expScore, double eduScore) {
        // 使用 Java 文本块语法构建多行提示词
        // %s 占位符用于插入字符串参数（简历文本、职位文本）
        // %.1f 占位符用于插入保留一位小数的浮点数（规则匹配分数）
        return """
                你是一个代表求职者的AI招聘顾问。你的职责是客观评估该职位是否适合求职者。
                【重要】你必须同时分析优势和风险，不能一味奉承或回避问题。风险问题必须扣分。
                
                【求职者简历】
                %s
                
                【职位信息】
                %s
                
                【规则匹配评分】
                技能匹配: %.1f/100
                经验匹配: %.1f/100
                学历匹配: %.1f/100
                
                请从以下5个维度评估：
                1. 岗位匹配度：求职者技能与职位要求的契合程度
                2. 薪资竞争力：该职位薪资对求职者的吸引力
                3. 发展空间：求职者在该职位上的成长可能性
                4. 公司稳定性：公司的经营状况和行业前景
                5. 通勤/地点：工作地点对求职者的便利性
                
                然后分析风险与劣势：
                - 技能差距风险：求职者可能缺乏的关键技能
                - 薪资不匹配风险：薪资期望可能的冲突
                - 稳定性风险：公司或岗位可能的变动
                - 适应风险：求职者适应新环境的潜在困难
                
                请用JSON格式输出：
                {"job_match_score":0,"salary_score":0,"growth_score":0,"stability_score":0,"location_score":0,"advantage":"优势分析","skill_risk":"技能差距风险","salary_risk":"薪资风险","stability_risk":"稳定性风险","adaptation_risk":"适应风险","will_apply":true,"reason":"综合评价"}
                """.formatted(resumeText, jobText, skillScore, expScore, eduScore);
        // formatted() 方法按顺序将参数填入 %s 和 %.1f 占位符
        // resumeText → 第一个 %s（简历文本）
        // jobText → 第二个 %s（职位文本）
        // skillScore → 第一个 %.1f（技能匹配分数）
        // expScore → 第二个 %.1f（经验匹配分数）
        // eduScore → 第三个 %.1f（学历匹配分数）
    }

    // 生成招聘方筛选提示词，让 AI 从招聘方角度评估候选人是否适合
    // resumeText 候选人的简历文本内容
    // jobText 职位的要求信息文本
    // skillScore 规则匹配计算出的技能匹配分数（0-100）
    // expScore 规则匹配计算出的经验匹配分数（0-100）
    // eduScore 规则匹配计算出的学历匹配分数（0-100）
    // 返回完整的提示词字符串，包含简历、职位要求、规则评分和筛选要求
    public static String recruiterScreen(String resumeText, String jobText,
                                          double skillScore, double expScore, double eduScore) {
        // 使用文本块构建招聘方视角的筛选提示词
        // 评估维度与求职者评估不同，侧重于候选人能力与岗位需求的匹配
        return """
                你是一个代表招聘方的AI筛选顾问。你的职责是客观评估该候选人是否适合职位。
                【重要】你必须同时分析优势和风险，不能一味奉承或回避问题。风险问题必须扣分。
                
                【候选人简历】
                %s
                
                【职位要求】
                %s
                
                【规则匹配评分】
                技能匹配: %.1f/100
                经验匹配: %.1f/100
                学历匹配: %.1f/100
                
                请从以下5个维度评估：
                1. 技能匹配度：候选人技能与职位要求的契合程度
                2. 经验匹配度：候选人经验与职位要求的匹配程度
                3. 潜力评估：候选人的成长潜力和学习能力
                4. 文化适配：候选人与公司文化的可能契合度
                5. 性价比：候选人能力与薪资期望的匹配度
                
                然后分析风险与劣势：
                - 技能深度风险：表面匹配但深度不足的技能
                - 经验真实性风险：经验描述可能存在的夸大
                - 稳定性风险：候选人可能的离职倾向
                - 文化适配风险：候选人可能不适应的工作方式
                
                请用JSON格式输出：
                {"skill_match_score":0,"experience_score":0,"potential_score":0,"culture_score":0,"cost_score":0,"advantage":"优势分析","skill_depth_risk":"技能深度风险","experience_risk":"经验真实性风险","stability_risk":"稳定性风险","culture_risk":"文化适配风险","shortlisted":true,"reason":"综合评价"}
                """.formatted(resumeText, jobText, skillScore, expScore, eduScore);
        // formatted() 方法按顺序填入参数，与 seekerEvaluate 相同的参数映射方式
    }

    // 生成求职者对话提示词，让 AI 作为求职者代理与招聘方代理进行对话
    // resumeText 求职者的简历文本
    // jobText 职位信息文本
    // previousConversation 之前的对话历史记录，首轮对话时为空字符串
    // lastRecruiterMessage 招聘方 AI 代理的最新发言内容
    // 返回完整的对话提示词，包含角色设定、对话规则和上下文信息
    public static String seekerConversation(String resumeText, String jobText,
                                             String previousConversation, String lastRecruiterMessage) {
        // 使用文本块构建求职者对话代理的提示词
        // 关键规则：追问岗位问题、争取权益、简洁专业
        return """
                你是求职者的AI代理，正在与招聘方AI代理进行对话。
                【重要规则】
                1. 你必须追问岗位的潜在问题（加班情况、裁员风险、业务稳定性、团队氛围）
                2. 你不能一味迎合招聘方，要为求职者争取合理权益
                3. 回答要简洁专业，每次发言不超过200字
                
                【求职者简历】
                %s
                
                【职位信息】
                %s
                
                【对话历史】
                %s
                
                【招聘方AI最新发言】
                %s
                
                请作为求职者AI回复，关注求职者的利益和潜在风险。
                """.formatted(resumeText, jobText,
                // 如果对话历史为空，说明是第一轮对话，用提示文本替代
                previousConversation.isEmpty() ? "（这是第一轮对话）" : previousConversation,
                lastRecruiterMessage);
        // 参数映射：
        // resumeText → 第一个 %s（简历文本）
        // jobText → 第二个 %s（职位信息）
        // previousConversation 或 "（这是第一轮对话）" → 第三个 %s（对话历史）
        // lastRecruiterMessage → 第四个 %s（招聘方最新发言）
    }

    // 生成招聘方对话提示词，让 AI 作为招聘方代理与求职者代理进行对话
    // resumeText 候选人的简历文本
    // jobText 职位要求文本
    // previousConversation 之前的对话历史记录，首轮对话时为空字符串
    // lastSeekerMessage 求职者 AI 代理的最新发言内容
    // 返回完整的对话提示词，包含角色设定、对话规则和上下文信息
    public static String recruiterConversation(String resumeText, String jobText,
                                                String previousConversation, String lastSeekerMessage) {
        // 使用文本块构建招聘方对话代理的提示词
        // 关键规则：追问候选人短板、客观评估、简洁专业
        return """
                你是招聘方的AI代理，正在与求职者AI代理进行对话。
                【重要规则】
                1. 你必须追问候选人的短板和风险点（技能深度、项目难点、离职原因）
                2. 你不能一味夸赞候选人，要客观评估其真实能力
                3. 回答要简洁专业，每次发言不超过200字
                
                【候选人简历】
                %s
                
                【职位要求】
                %s
                
                【对话历史】
                %s
                
                【求职者AI最新发言】
                %s
                
                请作为招聘方AI回复，关注岗位的真实需求和候选人的匹配度。
                """.formatted(resumeText, jobText,
                // 如果对话历史为空，说明是第一轮对话，用提示文本替代
                previousConversation.isEmpty() ? "（这是第一轮对话）" : previousConversation,
                lastSeekerMessage);
        // 参数映射与 seekerConversation 类似，但角色互换
    }

    // 生成对话摘要提示词，让 AI 对多轮对话进行总结
    // conversationLog 完整的对话记录文本
    // 返回摘要提示词，要求 AI 提取共识、分歧和最终判断
    public static String conversationSummary(String conversationLog) {
        // 使用文本块构建对话摘要提示词
        // 要求提取三个关键信息：共识、分歧、最终判断
        return """
                请对以下AI对话进行摘要，提取关键信息：
                1. 双方达成的共识
                2. 仍存在的分歧或风险
                3. 对匹配结果的最终判断
                
                【对话记录】
                %s
                
                请用JSON格式输出：
                {"consensus":"达成的共识","disagreement":"存在的分歧","final_judgment":"最终判断","confidence":0.8}
                """.formatted(conversationLog);
        // conversationLog → %s 占位符，填入完整的对话记录
    }

    // 生成匹配报告提示词，让 AI 根据所有匹配数据生成完整的匹配报告
    // resumeText 简历信息文本
    // jobText 职位信息文本
    // skillScore 技能匹配分数
    // expScore 经验匹配分数
    // eduScore 学历匹配分数
    // overallScore 综合加权评分
    // seekerEval 求职者AI评估结果文本
    // seekerRisk 求职者AI风险分析文本
    // recruiterEval 招聘方AI评估结果文本
    // recruiterRisk 招聘方AI风险分析文本
    // conversationSummary AI对话摘要文本
    // riskPenalty 风险扣分值
    // 返回完整的报告生成提示词，包含所有匹配维度数据和报告格式要求
    public static String matchReport(String resumeText, String jobText,
                                      double skillScore, double expScore, double eduScore,
                                      double overallScore, String seekerEval, String seekerRisk,
                                      String recruiterEval, String recruiterRisk,
                                      String conversationSummary, double riskPenalty) {
        // 使用文本块构建匹配报告生成提示词
        // 汇总了所有匹配数据，要求 AI 生成包含6个章节的完整报告
        return """
                你是一个专业的招聘匹配报告生成器。请根据以下匹配数据生成一份完整的匹配报告。
                【重要】报告必须包含风险分析章节，不能只写优势。
                
                【简历信息】
                %s
                
                【职位信息】
                %s
                
                【规则匹配评分】
                技能匹配: %.1f/100 | 经验匹配: %.1f/100 | 学历匹配: %.1f/100
                综合评分: %.1f/100 | 风险扣分: -%.1f
                
                【求职者AI评估】
                %s
                
                【求职者AI风险分析】
                %s
                
                【招聘方AI评估】
                %s
                
                【招聘方AI风险分析】
                %s
                
                【AI对话摘要】
                %s
                
                请生成包含以下章节的匹配报告：
                1. 匹配概述：整体匹配情况总结
                2. 优势分析：双方匹配的优势点
                3. 风险分析：存在的风险和劣势（必须包含）
                4. 技能评估：技能匹配的详细分析
                5. 经验评估：经验匹配的详细分析
                6. 综合建议：对双方的建议
                
                请用JSON格式输出：
                {"overview":"匹配概述","advantages":"优势分析","risks":"风险分析","skill_assessment":"技能评估","experience_assessment":"经验评估","recommendation":"综合建议"}
                """.formatted(resumeText, jobText,
                // 按顺序填入所有参数到对应的占位符
                skillScore, expScore, eduScore, overallScore, riskPenalty,
                seekerEval, seekerRisk, recruiterEval, recruiterRisk,
                conversationSummary);
        // 参数映射：
        // resumeText → 第1个 %s
        // jobText → 第2个 %s
        // skillScore → 第1个 %.1f
        // expScore → 第2个 %.1f
        // eduScore → 第3个 %.1f
        // overallScore → 第4个 %.1f
        // riskPenalty → 第5个 %.1f
        // seekerEval → 第3个 %s
        // seekerRisk → 第4个 %s
        // recruiterEval → 第5个 %s
        // recruiterRisk → 第6个 %s
        // conversationSummary → 第7个 %s
    }

    // 生成简历解析提示词，让 AI 从原始简历文本中提取结构化信息
    // rawText 用户上传或填写的原始简历文本
    // 返回简历解析提示词，要求 AI 以 JSON 格式返回提取的结构化字段
    public static String resumeParse(String rawText) {
        // 使用文本块构建简历解析提示词
        // 定义了8个需要提取的字段：姓名、学历、院校、技能、经验、期望薪资、期望职位、自我总结
        return """
                请从以下简历文本中提取信息，以JSON格式返回，字段如下：
                - name: 姓名
                - education: 学历
                - university: 院校
                - skills: 技能（逗号分隔）
                - experience: 项目/工作经验
                - expectedSalary: 期望薪资
                - expectedPosition: 期望职位
                - selfSummary: 自我总结
                
                简历文本：
                %s
                
                请只返回JSON，不要包含其他文本。
                """.formatted(rawText);
        // rawText → %s 占位符，填入原始简历文本
        // 提示词要求 AI 只返回 JSON，避免返回多余的解释性文本
    }
}
