// 匹配调度器：定时扫描所有开启AI匹配的岗位和简历，通过规则粗筛后触发AI精筛
// 设计思路：每30分钟自动执行一轮匹配，每轮最多触发5个匹配任务，避免一次性涌入过多AI调用
// initialDelay=60秒确保应用启动完成后再开始匹配，避免启动期资源竞争
package org.example.atoa.scheduler;

// Lombok注解：自动生成包含所有final字段的构造函数，用于依赖注入
import lombok.RequiredArgsConstructor;
// Lombok注解：自动生成SLF4J日志对象log
import lombok.extern.slf4j.Slf4j;
// 候选人过滤器：基于规则的粗筛算法，用于在AI精筛前快速过滤不匹配的简历
import org.example.atoa.matchengine.CandidateFilter;
// 岗位实体类
import org.example.atoa.model.entity.JobPosting;
// 岗位状态枚举（OPEN/CLOSED等）
import org.example.atoa.model.enums.JobStatus;
// 岗位数据访问层
import org.example.atoa.repository.JobPostingRepository;
// 匹配结果数据访问层，用于检查去重
import org.example.atoa.repository.MatchResultRepository;
// 简历数据访问层
import org.example.atoa.repository.ResumeRepository;
// 匹配服务：负责创建匹配记录、调用AI工作流、保存匹配结果
import org.example.atoa.service.MatchService;
// Spring定时任务注解，标记方法为定时执行
import org.springframework.scheduling.annotation.Scheduled;
// Spring组件注解，将该类注册为Spring Bean
import org.springframework.stereotype.Component;

import java.util.List;

// @Slf4j：自动生成 log 对象，用于记录日志
@Slf4j
// @Component：将该类注册为Spring管理的Bean，使@Scheduled注解生效
@Component
// @RequiredArgsConstructor：自动生成包含所有final字段的构造函数，Spring通过构造函数注入依赖
@RequiredArgsConstructor
public class MatchScheduler {

    // 岗位数据访问层，用于查询开启AI匹配的岗位
    private final JobPostingRepository jobPostingRepository;
    // 简历数据访问层，用于查询开启AI匹配的简历
    private final ResumeRepository resumeRepository;
    // 匹配结果数据访问层，用于检查某对简历-岗位是否已经匹配过（去重）
    private final MatchResultRepository matchResultRepository;
    // 匹配服务，用于触发AI精筛流程
    private final MatchService matchService;

    // 每次触发匹配之间的间隔时间（毫秒），5秒间隔避免AI API被瞬间打爆
    private static final long INTER_MATCH_DELAY_MS = 5000;
    // 每轮定时任务最多触发的匹配数量，限制为5个，防止一轮任务过多导致资源耗尽
    private static final int MAX_MATCHES_PER_ROUND = 5;

    // 定时匹配任务：每30分钟执行一次，应用启动后延迟60秒首次执行
    // fixedDelay = 30 * 60 * 1000：上一次执行结束后间隔30分钟再执行下一次
    // initialDelay = 60 * 1000：应用启动后等待60秒再首次执行，避免启动期资源竞争
    @Scheduled(fixedDelay = 30 * 60 * 1000, initialDelay = 60 * 1000)
    public void scheduledMatch() {
        // 记录定时任务开始日志
        log.info("[MatchScheduler] Scheduled match task started");

        // 查询所有开启了AI匹配且状态为OPEN的岗位列表
        List<JobPosting> aiJobs = jobPostingRepository.findByIsAiEnabledAndStatus(true, JobStatus.OPEN);
        // 查询所有开启了AI匹配的简历列表
        List<org.example.atoa.model.entity.Resume> aiResumes = resumeRepository.findByIsAiEnabled(true);

        // 如果没有AI岗位或AI简历，跳过本轮匹配
        if (aiJobs.isEmpty() || aiResumes.isEmpty()) {
            // 记录跳过原因：岗位数和简历数
            log.info("[MatchScheduler] No AI-enabled jobs({}) or resumes({}), skipping", aiJobs.size(), aiResumes.size());
            return;  // 直接返回，等待下一轮
        }

        // 本轮成功触发的匹配数量计数器
        int matchCount = 0;
        // 因已存在匹配记录而跳过的数量计数器
        int skipCount = 0;

        // 遍历每个AI岗位，为其寻找合适的候选人
        for (JobPosting job : aiJobs) {
            // 检查是否已达到本轮最大匹配数量限制
            if (matchCount >= MAX_MATCHES_PER_ROUND) {
                // 记录停止原因
                log.info("[MatchScheduler] Reached max matches per round ({}), stopping", MAX_MATCHES_PER_ROUND);
                break;  // 跳出外层循环，结束本轮
            }

            // 使用CandidateFilter粗筛算法为当前岗位筛选合适的候选人
            // 返回按总分降序排列、通过阈值的候选人列表（最多10人）
            List<CandidateFilter.CandidateScore> candidates =
                    CandidateFilter.filterCandidates(job, aiResumes);

            // 遍历每个粗筛通过的候选人
            for (CandidateFilter.CandidateScore cs : candidates) {
                // 再次检查是否已达到本轮最大匹配数量限制
                if (matchCount >= MAX_MATCHES_PER_ROUND) {
                    // 记录停止原因
                    log.info("[MatchScheduler] Reached max matches per round ({}), stopping", MAX_MATCHES_PER_ROUND);
                    break;  // 跳出内层循环
                }

                // 获取候选人简历ID
                Long resumeId = cs.getResume().getId();
                // 获取当前岗位ID
                Long jobId = job.getId();

                // 去重检查：如果这对简历-岗位已经存在匹配记录，跳过
                if (matchResultRepository.existsByResumeIdAndJobId(resumeId, jobId)) {
                    skipCount++;  // 跳过计数+1
                    continue;     // 继续下一个候选人
                }

                // 记录即将触发的匹配信息，包括简历ID、岗位ID和粗筛得分
                log.info("[MatchScheduler] Triggering match: resumeId={}, jobId={}, score={}",
                        resumeId, jobId, String.format("%.1f", cs.getTotalScore()));

                try {
                    // 调用MatchService触发AI精筛流程（异步执行，立即返回）
                    matchService.startMatch(resumeId, jobId);
                    // 成功触发计数+1
                    matchCount++;
                    // 线程休眠5秒，避免短时间内触发过多AI调用
                    Thread.sleep(INTER_MATCH_DELAY_MS);
                } catch (InterruptedException e) {
                    // 线程被中断（如应用关闭），恢复中断标志位
                    Thread.currentThread().interrupt();
                    // 记录中断警告
                    log.warn("[MatchScheduler] Interrupted during match delay");
                    break;  // 跳出内层循环
                } catch (Exception e) {
                    // 触发匹配失败，记录错误日志但不中断整个任务
                    log.error("[MatchScheduler] Failed to start match: resumeId={}, jobId={}",
                            resumeId, jobId, e);
                }
            }
        }

        // 记录本轮定时任务的执行结果：成功触发数和跳过数
        log.info("[MatchScheduler] Scheduled match task completed: matched={}, skipped={}", matchCount, skipCount);
    }
}
