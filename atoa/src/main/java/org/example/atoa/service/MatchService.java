// 匹配服务：核心业务逻辑层，负责简历与岗位的AI匹配全流程管理
// 包括：创建匹配记录、调用AI工作流、保存匹配结果、持久化对话记录、求职者/招聘方决策
// 关键设计：将事务拆分为独立的短事务方法，AI调用期间不持有数据库连接，避免连接池耗尽
package org.example.atoa.service;

// Lombok注解：自动生成包含所有final字段的构造函数
import lombok.RequiredArgsConstructor;
// Lombok注解：自动生成SLF4J日志对象
import lombok.extern.slf4j.Slf4j;
// 自定义业务异常，用于抛出可预期的业务错误
import org.example.atoa.common.BusinessException;
// 候选人过滤器：基于规则的粗筛算法
import org.example.atoa.matchengine.CandidateFilter;
// AI匹配工作流的状态记录，包含各阶段评分和对话日志
import org.example.atoa.matchengine.MatchState;
// AI匹配工作流：基于LangGraph4j构建的多Agent协作图
import org.example.atoa.matchengine.MatchWorkflow;
// 匹配结果响应DTO，用于向前端返回匹配结果数据
import org.example.atoa.model.dto.response.MatchResultResponse;
// AI对话记录实体，存储匹配过程中的Agent对话内容
import org.example.atoa.model.entity.AiConversation;
// 岗位实体类
import org.example.atoa.model.entity.JobPosting;
// 匹配结果实体类
import org.example.atoa.model.entity.MatchResult;
// 简历实体类
import org.example.atoa.model.entity.Resume;
// 岗位状态枚举
import org.example.atoa.model.enums.JobStatus;
// 匹配状态枚举（PENDING/RECOMMENDED/REJECTED等）
import org.example.atoa.model.enums.MatchStatus;
// AI对话记录数据访问层
import org.example.atoa.repository.AiConversationRepository;
// 岗位数据访问层
import org.example.atoa.repository.JobPostingRepository;
// 匹配结果数据访问层
import org.example.atoa.repository.MatchResultRepository;
// 简历数据访问层
import org.example.atoa.repository.ResumeRepository;
// SSE推送管理器，用于向前端实时推送匹配进度
import org.example.atoa.sse.SseManager;
// Spring异步执行注解，标记方法在独立线程池中执行
import org.springframework.scheduling.annotation.Async;
// Spring服务层注解，将该类注册为Spring Bean
import org.springframework.stereotype.Service;
// Spring事务注解，标记方法在数据库事务中执行
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// @Slf4j：自动生成日志对象
@Slf4j
// @Service：标记为Spring服务层Bean
@Service
// @RequiredArgsConstructor：自动生成构造函数注入依赖
@RequiredArgsConstructor
public class MatchService {

    // 匹配结果数据访问层，用于CRUD匹配记录
    private final MatchResultRepository matchResultRepository;
    // 简历数据访问层，用于查询简历信息
    private final ResumeRepository resumeRepository;
    // 岗位数据访问层，用于查询岗位信息
    private final JobPostingRepository jobPostingRepository;
    // AI对话记录数据访问层，用于保存匹配过程中的对话
    private final AiConversationRepository aiConversationRepository;
    // AI匹配工作流，包含求职者Agent和招聘方Agent的协作逻辑
    private final MatchWorkflow matchWorkflow;
    // SSE推送管理器，用于实时向前端推送匹配进度和结果
    private final SseManager sseManager;
    // 通知服务，用于发送站内通知
    private final NotificationService notificationService;

    // ========== 启动匹配流程（异步执行，无事务） ==========
    // 核心设计：此方法不加@Transactional，避免AI调用期间长时间持有数据库连接
    // DB操作拆分到独立的@Transactional方法中，每个方法只短暂持有连接（毫秒级）
    @Async  // 在Spring异步线程池中执行，调用方立即返回
    public void startMatch(Long resumeId, Long jobId) {
        // 第一步：在独立事务中创建匹配记录，获取初始化上下文（包含ID、用户ID、文本等）
        MatchInitContext ctx = createMatchRecord(resumeId, jobId);
        // 如果创建失败（如简历不存在），ctx为null，直接返回
        if (ctx == null) return;

        // 从上下文中提取匹配ID，后续所有操作都通过ID引用而非实体对象
        Long matchId = ctx.matchId();
        // 求职者用户ID，用于SSE推送和通知
        Long seekerUserId = ctx.seekerUserId();
        // 招聘者用户ID
        Long recruiterUserId = ctx.recruiterUserId();
        // 岗位标题，用于通知消息
        String jobTitle = ctx.jobTitle();
        // 简历姓名，用于通知消息
        String resumeName = ctx.resumeName();

        // 通过SSE向求职者推送"匹配开始"事件
        sseManager.sendEvent(seekerUserId, "match_start",
                "匹配开始", Map.of("matchId", matchId, "jobTitle", jobTitle));
        // 通过SSE向招聘者推送"收到新匹配"事件
        sseManager.sendEvent(recruiterUserId, "match_start",
                "收到新匹配", Map.of("matchId", matchId, "resumeName", resumeName));

        try {
            // 从上下文中获取简历文本（已格式化为AI可读的文本）
            String resumeText = ctx.resumeText();
            // 从上下文中获取岗位文本
            String jobText = ctx.jobText();

            // 构建AI工作流的初始状态Map
            Map<String, Object> initial = new HashMap<>();
            initial.put(MatchState.RESUME_ID, resumeId);    // 简历ID，供工作流引用
            initial.put(MatchState.JOB_ID, jobId);          // 岗位ID
            initial.put(MatchState.RESUME_TEXT, resumeText); // 简历文本，供AI分析
            initial.put(MatchState.JOB_TEXT, jobText);      // 岗位文本
            initial.put(MatchState.STAGE, "INIT");          // 初始阶段标记

            // 构建LangGraph4j工作流图（包含求职者Agent和招聘方Agent节点）
            var compiledGraph = matchWorkflow.buildGraph();

            // 流式执行工作流，遍历每个节点的输出
            for (var nodeOutput : compiledGraph.stream(initial)) {
                // 获取当前工作流阶段名称
                String stage = nodeOutput.state().stage();
                // 记录工作流阶段日志
                log.info("Match workflow stage: {}", stage);

                // 向求职者推送进度事件
                sseManager.sendEvent(seekerUserId, "match_progress",
                        stage, Map.of("matchId", matchId, "stage", stage));
                // 向招聘者推送进度事件
                sseManager.sendEvent(recruiterUserId, "match_progress",
                        stage, Map.of("matchId", matchId, "stage", stage));
            }

            // 获取工作流的最终状态（取Stream的最后一个元素）
            var finalState = compiledGraph.stream(initial).stream()
                    .reduce((first, second) -> second)  // 保留最后一个元素
                    .orElse(null);                       // 如果没有元素则返回null

            // 如果工作流正常完成，保存匹配结果和对话记录
            if (finalState != null) {
                // 在独立事务中保存匹配结果（评分、建议、通知等）
                saveMatchResult(matchId, seekerUserId, recruiterUserId, jobTitle, resumeName, finalState.state());
                // 在独立事务中持久化AI对话记录
                persistConversation(matchId, finalState.state());
            }

        } catch (Exception e) {
            // AI工作流执行异常，记录错误日志
            log.error("Match workflow failed: resumeId={}, jobId={}", resumeId, jobId, e);
            // 在独立事务中保存错误状态
            saveMatchError(matchId, e.getMessage());

            // 向求职者推送匹配失败事件
            sseManager.sendEvent(seekerUserId, "match_error",
                    "匹配失败", Map.of("matchId", matchId, "error", e.getMessage()));
            // 向招聘者推送匹配失败事件
            sseManager.sendEvent(recruiterUserId, "match_error",
                    "匹配失败", Map.of("matchId", matchId, "error", e.getMessage()));
        }
    }

    // ========== 创建匹配记录（独立短事务） ==========
    // 在事务中完成：验证简历/岗位 → 创建PENDING状态匹配记录 → 返回初始化上下文
    // 事务范围仅覆盖DB读写，不包含AI调用，连接持有时间为毫秒级
    @Transactional
    public MatchInitContext createMatchRecord(Long resumeId, Long jobId) {
        // 根据ID查询简历，不存在则抛出业务异常
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new BusinessException("简历不存在"));
        // 根据ID查询岗位，不存在则抛出业务异常
        JobPosting job = jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new BusinessException("职位不存在"));

        // 校验简历是否开启了AI匹配
        if (!resume.getIsAiEnabled()) {
            throw new BusinessException("该简历未开启AI匹配");
        }
        // 校验岗位是否开启了AI匹配
        if (!job.getIsAiEnabled()) {
            throw new BusinessException("该职位未开启AI匹配");
        }

        // 创建匹配结果实体，初始状态为PENDING，默认脱敏
        MatchResult matchResult = MatchResult.builder()
                .resume(resume)                     // 关联简历
                .job(job)                           // 关联岗位
                .status(MatchStatus.PENDING)        // 初始状态：待处理
                .isDesensitized(true)               // 默认脱敏，保护求职者隐私
                .build();
        // 保存到数据库并获取含ID的实体
        matchResult = matchResultRepository.save(matchResult);

        // 返回初始化上下文，包含后续AI调用和通知所需的所有信息
        // 这样AI调用期间就不需要再访问懒加载代理，避免LazyInitializationException
        return new MatchInitContext(
                matchResult.getId(),                // 匹配记录ID
                resume.getUser().getId(),            // 求职者用户ID
                job.getUser().getId(),               // 招聘者用户ID
                job.getTitle(),                      // 岗位标题
                resume.getName(),                    // 求职者姓名
                buildResumeText(resume),             // 格式化的简历文本
                buildJobText(job)                    // 格式化的岗位文本
        );
    }

    // ========== 保存匹配结果（独立短事务） ==========
    // 将AI工作流的最终评分和建议写入数据库，并发送通知和SSE推送
    // 参数直接传入userId等，避免在事务中访问懒加载代理
    @Transactional
    public void saveMatchResult(Long matchId, Long seekerUserId, Long recruiterUserId,
                                String jobTitle, String resumeName, MatchState state) {
        // 根据ID查询匹配记录
        MatchResult matchResult = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new BusinessException("匹配结果不存在"));

        // 设置综合评分（四舍五入取整）
        matchResult.setOverallScore((int) Math.round(state.overallScore()));
        // 设置求职者视角的技能匹配评分
        matchResult.setSeekerScore((int) Math.round(state.skillMatchScore()));
        // 设置求职者视角的评估理由
        matchResult.setSeekerReason(state.seekerEvaluation());
        // 设置求职者视角的风险提示
        matchResult.setSeekerRisk(state.seekerRisk());
        // 设置求职者是否愿意申请
        matchResult.setSeekerWillApply(state.seekerWillApply());
        // 设置招聘者视角的经验匹配评分
        matchResult.setRecruiterScore((int) Math.round(state.experienceScore()));
        // 设置招聘者视角的评估理由
        matchResult.setRecruiterReason(state.recruiterEvaluation());
        // 设置招聘者视角的风险提示
        matchResult.setRecruiterRisk(state.recruiterRisk());
        // 设置招聘者是否初筛通过
        matchResult.setRecruiterShortlisted(state.recruiterShortlisted());
        // 设置匹配建议（HIGHLY_MATCHED/MATCHED/NOT_MATCHED等）
        matchResult.setRecommendation(state.matchResult());
        // 设置详细匹配报告
        matchResult.setReport(state.matchReport());

        // 根据AI建议设置匹配状态
        if ("HIGHLY_MATCHED".equals(state.matchResult()) || "MATCHED".equals(state.matchResult())) {
            matchResult.setStatus(MatchStatus.RECOMMENDED);  // 匹配成功，推荐
        } else {
            matchResult.setStatus(MatchStatus.REJECTED);     // 不匹配，拒绝
        }

        // 保存更新后的匹配结果
        matchResultRepository.save(matchResult);

        // 安全获取建议文本，避免null导致字符串拼接异常
        String recommendation = state.matchResult() != null ? state.matchResult() : "";
        // 向求职者发送匹配结果通知
        // 使用字符串拼接而非String.format，避免AI返回文本中的%字符导致UnknownFormatConversionException
        notificationService.sendNotification(
                seekerUserId,                                                     // 求职者用户ID
                org.example.atoa.model.enums.NotificationType.MATCH_RESULT,      // 通知类型：匹配结果
                "匹配结果通知",                                                    // 通知标题
                "您与「" + jobTitle + "」的匹配评分为 " + matchResult.getOverallScore() + " 分，结果：" + recommendation,  // 通知内容
                "/match/" + matchResult.getId()                                   // 点击跳转路径
        );

        // 向招聘者发送匹配结果通知
        notificationService.sendNotification(
                recruiterUserId,                                                  // 招聘者用户ID
                org.example.atoa.model.enums.NotificationType.MATCH_RESULT,      // 通知类型
                "新匹配结果",                                                      // 通知标题
                "收到与「" + resumeName + "」的匹配，评分 " + matchResult.getOverallScore() + " 分",  // 通知内容
                "/match/" + matchResult.getId()                                   // 跳转路径
        );

        // 通过SSE向求职者推送匹配完成事件
        sseManager.sendEvent(seekerUserId, "match_complete",
                "匹配完成", Map.of("matchId", matchResult.getId(), "score", matchResult.getOverallScore()));
        // 通过SSE向招聘者推送匹配完成事件
        sseManager.sendEvent(recruiterUserId, "match_complete",
                "匹配完成", Map.of("matchId", matchResult.getId(), "score", matchResult.getOverallScore()));
    }

    // ========== 保存匹配错误状态（独立短事务） ==========
    // 当AI工作流执行异常时，将匹配记录标记为REJECTED并记录错误信息
    @Transactional
    public void saveMatchError(Long matchId, String errorMessage) {
        // 查找匹配记录，如果存在则更新状态
        matchResultRepository.findById(matchId).ifPresent(matchResult -> {
            matchResult.setStatus(MatchStatus.REJECTED);                    // 设置为拒绝状态
            matchResult.setReport("匹配流程异常: " + errorMessage);          // 记录错误信息到报告字段
            matchResultRepository.save(matchResult);                        // 保存更新
        });
    }

    // ========== 持久化AI对话记录（独立短事务） ==========
    // 将AI工作流中求职者Agent和招聘者Agent的对话内容解析并保存到数据库
    @Transactional
    public void persistConversation(Long matchId, MatchState state) {
        // 根据ID查询匹配记录，用于关联对话
        MatchResult matchResult = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new BusinessException("匹配结果不存在"));

        // 获取对话日志文本
        String conversationLog = state.conversationLog();
        // 如果对话日志为空，无需持久化
        if (conversationLog == null || conversationLog.isBlank()) return;

        try {
            // 按换行符拆分对话日志为多条记录
            String[] rounds = conversationLog.split("\n");
            // 遍历每条对话记录
            for (String round : rounds) {
                // 跳过空行
                if (round.isBlank()) continue;

                // 默认说话者为SYSTEM（系统消息）
                String speaker = "SYSTEM";
                // 默认内容为整行文本
                String content = round;
                // 默认轮次为0
                int roundNum = 0;

                // 判断说话者：如果包含[SEEKER_AGENT]标记，则为求职者Agent
                if (round.contains("[SEEKER_AGENT]")) {
                    speaker = "SEEKER_AGENT";
                // 如果包含[RECRUITER_AGENT]标记，则为招聘者Agent
                } else if (round.contains("[RECRUITER_AGENT]")) {
                    speaker = "RECRUITER_AGENT";
                }

                // 尝试提取轮次编号，格式为[Round N]
                int roundIdx = round.indexOf("[Round ");
                if (roundIdx >= 0) {
                    try {
                        // 找到右括号位置
                        int endIdx = round.indexOf("]", roundIdx);
                        // 提取数字部分（跳过"[Round "这7个字符）
                        String roundStr = round.substring(roundIdx + 7, endIdx);
                        // 解析为整数
                        roundNum = Integer.parseInt(roundStr.trim());
                    } catch (Exception ignored) {}  // 解析失败则保持默认值0
                }

                // 尝试提取实际内容，格式为"标记]: 内容"
                int colonIdx = round.indexOf("]: ");
                if (colonIdx >= 0 && colonIdx < round.length() - 3) {
                    // 取"]: "之后的部分作为内容
                    content = round.substring(colonIdx + 3);
                }

                // 构建AI对话记录实体并保存
                AiConversation conversation = AiConversation.builder()
                        .matchResult(matchResult)     // 关联匹配记录
                        .round(roundNum)              // 轮次编号
                        .speaker(speaker)             // 说话者标识
                        .content(content.trim())      // 对话内容（去除前后空白）
                        .build();
                aiConversationRepository.save(conversation);
            }

            // 如果对话摘要不为空，保存为特殊的摘要记录
            if (!state.conversationSummary().isBlank()) {
                AiConversation summaryRecord = AiConversation.builder()
                        .matchResult(matchResult)          // 关联匹配记录
                        .round(999)                        // 特殊轮次编号，标识为摘要
                        .speaker("SYSTEM_SUMMARY")         // 特殊说话者标识
                        .content(state.conversationSummary())  // 摘要内容
                        .build();
                aiConversationRepository.save(summaryRecord);
            }

            // 记录对话持久化成功日志
            log.info("[MatchService] Persisted conversation for matchId={}", matchId);
        } catch (Exception e) {
            // 对话持久化失败不影响匹配结果，仅记录错误日志
            log.error("[MatchService] Failed to persist conversation: {}", e.getMessage());
        }
    }

    // ========== 匹配初始化上下文记录 ==========
    // 不可变数据载体，在createMatchRecord事务中创建，传递给非事务的startMatch方法
    // 包含AI调用和通知所需的全部信息，避免后续访问懒加载代理导致LazyInitializationException
    public record MatchInitContext(
            Long matchId,           // 匹配记录ID
            Long seekerUserId,      // 求职者用户ID
            Long recruiterUserId,   // 招聘者用户ID
            String jobTitle,        // 岗位标题
            String resumeName,      // 求职者姓名
            String resumeText,      // 格式化的简历文本（供AI分析）
            String jobText          // 格式化的岗位文本（供AI分析）
    ) {}

    // ========== 查询单个匹配结果 ==========
    public MatchResultResponse getMatchResult(Long matchId) {
        // 根据ID查询匹配记录，不存在则抛出异常
        MatchResult result = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new BusinessException("匹配结果不存在"));
        // 将实体转换为响应DTO返回
        return toResponse(result);
    }

    // ========== 根据简历ID查询匹配结果列表 ==========
    public List<MatchResultResponse> getMatchResultsByResume(Long resumeId) {
        // 查询该简历的所有匹配记录，转换为响应DTO列表
        return matchResultRepository.findByResumeId(resumeId).stream()
                .map(this::toResponse)   // 逐个转换为DTO
                .toList();               // 收集为不可变List
    }

    // ========== 根据岗位ID查询匹配结果列表 ==========
    public List<MatchResultResponse> getMatchResultsByJob(Long jobId) {
        // 查询该岗位的所有匹配记录，转换为响应DTO列表
        return matchResultRepository.findByJobId(jobId).stream()
                .map(this::toResponse)   // 逐个转换为DTO
                .toList();               // 收集为不可变List
    }

    // ========== 根据匹配ID查询AI对话记录 ==========
    public List<AiConversation> getConversationByMatchId(Long matchId) {
        // 按轮次升序查询该匹配的所有对话记录
        return aiConversationRepository.findByMatchResultIdOrderByRoundAsc(matchId);
    }

    // ========== 求职者手动触发匹配 ==========
    // 从求职者视角触发：为当前求职者的简历寻找匹配的岗位
    // 流程：获取简历 → 粗筛岗位 → 去重 → 逐个触发AI精筛
    public int triggerMatchForSeeker(Long userId) {
        // 根据用户ID查询简历，不存在则提示先创建
        Resume resume = resumeRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("请先创建简历"));

        // 校验简历是否开启了AI匹配
        if (!resume.getIsAiEnabled()) {
            throw new BusinessException("请先开启AI匹配");
        }

        // 查询所有开启AI匹配且状态为OPEN的岗位
        List<JobPosting> aiJobs = jobPostingRepository.findByIsAiEnabledAndStatus(true, JobStatus.OPEN);
        // 如果没有可用岗位，抛出提示
        if (aiJobs.isEmpty()) {
            throw new BusinessException("当前没有开启AI匹配的岗位");
        }

        // 使用CandidateFilter粗筛算法为人找岗位，返回按得分降序排列的岗位列表
        List<CandidateFilter.JobCandidateScore> candidates =
                CandidateFilter.filterJobs(resume, aiJobs);

        // 成功触发的匹配计数
        int matchCount = 0;
        // 遍历每个粗筛通过的岗位
        for (CandidateFilter.JobCandidateScore cs : candidates) {
            // 获取简历ID
            Long resumeId = resume.getId();
            // 获取岗位ID
            Long jobId = cs.getJob().getId();

            // 去重检查：如果已存在匹配记录则跳过
            if (matchResultRepository.existsByResumeIdAndJobId(resumeId, jobId)) {
                continue;
            }

            // 记录触发匹配日志
            log.info("[MatchService] Seeker trigger match: resumeId={}, jobId={}, score={}",
                    resumeId, jobId, String.format("%.1f", cs.getTotalScore()));

            try {
                // 触发AI精筛（异步执行）
                startMatch(resumeId, jobId);
                // 成功触发计数+1
                matchCount++;
                // 间隔2秒，避免AI API瞬间压力过大
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                // 线程被中断，恢复中断标志位并退出循环
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                // 触发失败，记录错误日志但继续处理下一个岗位
                log.error("[MatchService] Seeker trigger match failed: resumeId={}, jobId={}",
                        resumeId, jobId, e);
            }
        }

        // 记录触发完成日志
        log.info("[MatchService] Seeker trigger completed: userId={}, matched={}", userId, matchCount);
        // 返回成功触发的匹配数量
        return matchCount;
    }

    // ========== 求职者决策：是否申请该岗位 ==========
    @Transactional
    public void seekerDecide(Long matchId, Long userId, boolean willApply) {
        // 查询匹配记录
        MatchResult result = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new BusinessException("匹配结果不存在"));

        // 权限校验：只有该匹配的求职者才能操作
        if (!result.getResume().getUser().getId().equals(userId)) {
            throw new BusinessException("无权操作此匹配结果");
        }

        // 设置求职者是否愿意申请
        result.setSeekerWillApply(willApply);
        // 根据决策更新匹配状态
        if (willApply) {
            result.setStatus(MatchStatus.SEEKER_EVALUATED);  // 愿意申请，状态更新为求职者已评估
        } else {
            result.setStatus(MatchStatus.REJECTED);          // 不愿意，状态更新为拒绝
        }
        // 保存更新
        matchResultRepository.save(result);

        // 通过SSE向招聘者推送求职者决策事件
        sseManager.sendEvent(result.getJob().getUser().getId(), "seeker_decision",
                willApply ? "求职者有意向" : "求职者拒绝",    // 事件描述
                Map.of("matchId", matchId, "willApply", willApply));  // 事件数据
    }

    // ========== 招聘者决策：是否初筛通过 ==========
    @Transactional
    public void recruiterDecide(Long matchId, Long userId, boolean shortlisted) {
        // 查询匹配记录
        MatchResult result = matchResultRepository.findById(matchId)
                .orElseThrow(() -> new BusinessException("匹配结果不存在"));

        // 权限校验：只有该匹配的招聘者才能操作
        if (!result.getJob().getUser().getId().equals(userId)) {
            throw new BusinessException("无权操作此匹配结果");
        }

        // 设置招聘者是否初筛通过
        result.setRecruiterShortlisted(shortlisted);
        // 根据决策更新匹配状态
        if (shortlisted) {
            result.setStatus(MatchStatus.RECRUITER_SCREENED);  // 初筛通过
            result.setIsDesensitized(false);                    // 取消脱敏，招聘者可查看求职者真实信息
        } else {
            result.setStatus(MatchStatus.REJECTED);            // 未通过，拒绝
        }
        // 保存更新
        matchResultRepository.save(result);

        // 通过SSE向求职者推送招聘者决策事件
        sseManager.sendEvent(result.getResume().getUser().getId(), "recruiter_decision",
                shortlisted ? "招聘方已初筛通过" : "招聘方未通过",  // 事件描述
                Map.of("matchId", matchId, "shortlisted", shortlisted));  // 事件数据
    }

    // ========== 构建简历文本（供AI分析） ==========
    // 将简历实体的各字段格式化为结构化文本，方便AI阅读和理解
    private String buildResumeText(Resume resume) {
        StringBuilder sb = new StringBuilder();
        // 逐字段追加，仅追加非空字段
        if (resume.getName() != null) sb.append("姓名: ").append(resume.getName()).append("\n");
        if (resume.getAge() != null) sb.append("年龄: ").append(resume.getAge()).append("\n");
        if (resume.getEducation() != null) sb.append("学历: ").append(resume.getEducation()).append("\n");
        if (resume.getUniversity() != null) sb.append("院校: ").append(resume.getUniversity()).append("\n");
        if (resume.getYearsOfExperience() != null) sb.append("工作年限: ").append(resume.getYearsOfExperience()).append("年\n");
        if (resume.getSkills() != null) sb.append("技能: ").append(resume.getSkills()).append("\n");
        if (resume.getExperience() != null) sb.append("经验: ").append(resume.getExperience()).append("\n");
        if (resume.getExpectedSalary() != null) sb.append("期望薪资: ").append(resume.getExpectedSalary()).append("\n");
        if (resume.getExpectedPosition() != null) sb.append("期望职位: ").append(resume.getExpectedPosition()).append("\n");
        if (resume.getSelfSummary() != null) sb.append("自我总结: ").append(resume.getSelfSummary()).append("\n");
        return sb.toString();
    }

    // ========== 构建岗位文本（供AI分析） ==========
    // 将岗位实体的各字段格式化为结构化文本
    private String buildJobText(JobPosting job) {
        StringBuilder sb = new StringBuilder();
        // 逐字段追加，仅追加非空字段
        if (job.getTitle() != null) sb.append("职位: ").append(job.getTitle()).append("\n");
        if (job.getCompanyName() != null) sb.append("公司: ").append(job.getCompanyName()).append("\n");
        if (job.getLocation() != null) sb.append("地点: ").append(job.getLocation()).append("\n");
        if (job.getSalaryRange() != null) sb.append("薪资范围: ").append(job.getSalaryRange()).append("\n");
        if (job.getEducationRequired() != null) sb.append("学历要求: ").append(job.getEducationRequired()).append("\n");
        if (job.getExperienceRequired() != null) sb.append("经验要求: ").append(job.getExperienceRequired()).append("\n");
        if (job.getSkillsRequired() != null) sb.append("技能要求: ").append(job.getSkillsRequired()).append("\n");
        if (job.getJobDescription() != null) sb.append("职位描述: ").append(job.getJobDescription()).append("\n");
        if (job.getBonusPoints() != null) sb.append("加分项: ").append(job.getBonusPoints()).append("\n");
        return sb.toString();
    }

    // ========== 实体转响应DTO ==========
    // 将MatchResult实体转换为MatchResultResponse DTO，用于向前端返回数据
    private MatchResultResponse toResponse(MatchResult result) {
        return MatchResultResponse.builder()
                .id(result.getId())                     // 匹配记录ID
                .resumeId(result.getResume().getId())   // 简历ID
                .jobId(result.getJob().getId())         // 岗位ID
                // 如果脱敏则对姓名进行脱敏处理（如"张三" → "张*"），否则显示真实姓名
                .resumeName(result.getIsDesensitized()
                        ? org.example.atoa.util.DesensitizationUtil.desensitizeName(result.getResume().getName())
                        : result.getResume().getName())
                .jobTitle(result.getJob().getTitle())           // 岗位标题
                .seekerScore(result.getSeekerScore())           // 求职者评分
                .seekerReason(result.getSeekerReason())         // 求职者评估理由
                .seekerRisk(result.getSeekerRisk())             // 求职者风险提示
                .seekerWillApply(result.getSeekerWillApply())   // 求职者是否愿意申请
                .recruiterScore(result.getRecruiterScore())     // 招聘者评分
                .recruiterReason(result.getRecruiterReason())   // 招聘者评估理由
                .recruiterRisk(result.getRecruiterRisk())       // 招聘者风险提示
                .recruiterShortlisted(result.getRecruiterShortlisted())  // 招聘者是否初筛通过
                .overallScore(result.getOverallScore())         // 综合评分
                .status(result.getStatus().name())              // 匹配状态（转为字符串）
                .recommendation(result.getRecommendation())     // 匹配建议
                .report(result.getReport())                     // 详细报告
                .isDesensitized(result.getIsDesensitized())     // 是否脱敏
                .createdAt(result.getCreatedAt())               // 创建时间
                .updatedAt(result.getUpdatedAt())               // 更新时间
                .build();
    }
}
