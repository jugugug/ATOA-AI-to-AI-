// 匹配控制器：提供匹配相关的RESTful API接口
// 包括：启动匹配、手动触发匹配、查询匹配结果、查询对话记录、获取匹配报告、求职者/招聘者决策、AI调用统计
package org.example.atoa.controller;

// Lombok注解：自动生成包含所有final字段的构造函数
import lombok.RequiredArgsConstructor;
// 统一响应包装类，将返回值包装为标准格式{code, message, data}
import org.example.atoa.common.Result;
// AI调用日志记录器，用于统计AI调用次数和耗时
import org.example.atoa.matchengine.AiCallLogger;
// AI服务，提供AI调用统计和限流功能
import org.example.atoa.matchengine.AiService;
// 匹配结果响应DTO
import org.example.atoa.model.dto.response.MatchResultResponse;
// AI对话记录实体
import org.example.atoa.model.entity.AiConversation;
// 匹配服务，核心业务逻辑层
import org.example.atoa.service.MatchService;
// Spring方法级权限控制注解，基于角色限制访问
import org.springframework.security.access.prepost.PreAuthorize;
// Spring Security认证对象，包含当前登录用户信息
import org.springframework.security.core.Authentication;
// Spring REST控制器注解组合（@Controller + @ResponseBody）
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// @RestController：标记为REST控制器，方法返回值自动序列化为JSON
@RestController
// @RequestMapping：设置该控制器的基础路径为/match
@RequestMapping("/match")
// @RequiredArgsConstructor：自动生成构造函数注入依赖
@RequiredArgsConstructor
public class MatchController {

    // 匹配服务，处理匹配相关的核心业务逻辑
    private final MatchService matchService;
    // AI服务，提供AI调用统计和限流信息查询
    private final AiService aiService;

    // ========== 启动匹配 ==========
    // 接口：POST /match/start
    // 功能：根据简历ID和岗位ID启动AI匹配流程（异步执行）
    @PostMapping("/start")
    public Result<Void> startMatch(@RequestBody Map<String, Long> request) {
        // 从请求体中获取简历ID
        Long resumeId = request.get("resumeId");
        // 从请求体中获取岗位ID
        Long jobId = request.get("jobId");
        // 参数校验：简历ID和岗位ID都不能为空
        if (resumeId == null || jobId == null) {
            return Result.badRequest("resumeId和jobId不能为空");
        }
        // 调用匹配服务启动匹配（异步执行，立即返回）
        matchService.startMatch(resumeId, jobId);
        // 返回成功响应（无数据）
        return Result.success();
    }

    // ========== 求职者手动触发匹配 ==========
    // 接口：POST /match/trigger
    // 功能：求职者手动触发AI匹配，系统会为该求职者的简历寻找匹配的岗位
    // 权限：仅SEEKER角色可访问
    @PostMapping("/trigger")
    // @PreAuthorize：方法调用前进行权限检查，要求当前用户具有SEEKER角色
    @PreAuthorize("hasRole('SEEKER')")
    public Result<Map<String, Object>> triggerMatch(Authentication authentication) {
        // 从认证对象中获取当前登录用户的ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用匹配服务为求职者触发匹配，返回成功触发的匹配数量
        int matchCount = matchService.triggerMatchForSeeker(userId);
        // 返回成功响应，包含匹配数量
        return Result.success(Map.of("matchCount", matchCount));
    }

    // ========== 查询单个匹配结果 ==========
    // 接口：GET /match/{matchId}
    // 功能：根据匹配ID查询匹配结果详情
    @GetMapping("/{matchId}")
    public Result<MatchResultResponse> getMatchResult(@PathVariable Long matchId) {
        // 调用服务查询并返回匹配结果
        return Result.success(matchService.getMatchResult(matchId));
    }

    // ========== 根据简历ID查询匹配结果列表 ==========
    // 接口：GET /match/resume/{resumeId}
    // 功能：查询某份简历的所有匹配结果
    @GetMapping("/resume/{resumeId}")
    public Result<List<MatchResultResponse>> getByResume(@PathVariable Long resumeId) {
        // 调用服务查询该简历的匹配结果列表
        return Result.success(matchService.getMatchResultsByResume(resumeId));
    }

    // ========== 根据岗位ID查询匹配结果列表 ==========
    // 接口：GET /match/job/{jobId}
    // 功能：查询某个岗位的所有匹配结果
    @GetMapping("/job/{jobId}")
    public Result<List<MatchResultResponse>> getByJob(@PathVariable Long jobId) {
        // 调用服务查询该岗位的匹配结果列表
        return Result.success(matchService.getMatchResultsByJob(jobId));
    }

    // ========== 查询匹配对话记录 ==========
    // 接口：GET /match/{matchId}/conversation
    // 功能：查询某次匹配的AI对话记录（求职者Agent和招聘者Agent的对话过程）
    @GetMapping("/{matchId}/conversation")
    public Result<List<AiConversation>> getConversation(@PathVariable Long matchId) {
        // 调用服务查询对话记录列表
        return Result.success(matchService.getConversationByMatchId(matchId));
    }

    // ========== 获取匹配报告 ==========
    // 接口：GET /match/{matchId}/report
    // 功能：获取某次匹配的详细报告，包括评分、建议、风险分析等
    @GetMapping("/{matchId}/report")
    public Result<Map<String, Object>> getMatchReport(@PathVariable Long matchId) {
        // 先查询完整的匹配结果
        MatchResultResponse result = matchService.getMatchResult(matchId);
        // 将关键字段提取为Map返回，对null值做安全处理
        return Result.success(Map.of(
                "matchId", result.getId(),                                                                  // 匹配ID
                "overallScore", result.getOverallScore() != null ? result.getOverallScore() : 0,            // 综合评分（null默认0）
                "recommendation", result.getRecommendation() != null ? result.getRecommendation() : "",     // 匹配建议（null默认空串）
                "report", result.getReport() != null ? result.getReport() : "",                             // 详细报告（null默认空串）
                "seekerRisk", result.getSeekerRisk() != null ? result.getSeekerRisk() : "",                 // 求职者风险（null默认空串）
                "recruiterRisk", result.getRecruiterRisk() != null ? result.getRecruiterRisk() : "",        // 招聘者风险（null默认空串）
                "status", result.getStatus() != null ? result.getStatus() : ""                              // 匹配状态（null默认空串）
        ));
    }

    // ========== 求职者决策 ==========
    // 接口：PUT /match/{matchId}/seeker-decide?willApply=true/false
    // 功能：求职者决定是否申请该岗位
    // 权限：仅SEEKER角色可访问
    @PutMapping("/{matchId}/seeker-decide")
    // 权限检查：要求SEEKER角色
    @PreAuthorize("hasRole('SEEKER')")
    public Result<Void> seekerDecide(
            Authentication authentication,     // 当前登录用户认证信息
            @PathVariable Long matchId,        // 匹配记录ID
            @RequestParam boolean willApply) { // 是否愿意申请
        // 从认证对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用服务处理求职者决策
        matchService.seekerDecide(matchId, userId, willApply);
        // 返回成功响应
        return Result.success();
    }

    // ========== 招聘者决策 ==========
    // 接口：PUT /match/{matchId}/recruiter-decide?shortlisted=true/false
    // 功能：招聘者决定是否初筛通过该候选人
    // 权限：仅RECRUITER角色可访问
    @PutMapping("/{matchId}/recruiter-decide")
    // 权限检查：要求RECRUITER角色
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<Void> recruiterDecide(
            Authentication authentication,       // 当前登录用户认证信息
            @PathVariable Long matchId,          // 匹配记录ID
            @RequestParam boolean shortlisted) { // 是否初筛通过
        // 从认证对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用服务处理招聘者决策
        matchService.recruiterDecide(matchId, userId, shortlisted);
        // 返回成功响应
        return Result.success();
    }

    // ========== AI调用统计 ==========
    // 接口：GET /match/ai/stats
    // 功能：查询AI调用的统计数据，包括总调用次数、失败次数、平均耗时、当前限流使用量
    // 权限：仅ADMIN角色可访问
    @GetMapping("/ai/stats")
    // 权限检查：要求ADMIN角色
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> getAiStats() {
        // 获取AI调用日志记录器
        AiCallLogger logger = aiService.getCallLogger();
        // 返回统计数据Map
        return Result.success(Map.of(
                "totalCalls", logger.getTotalCalls(),                                   // AI总调用次数
                "failedCalls", logger.getFailedCalls(),                                 // AI调用失败次数
                "averageElapsedMs", logger.getAverageElapsedMs(),                       // AI调用平均耗时（毫秒）
                "currentRateLimitUsage", aiService.getRateLimiter().getCurrentCallCount()  // 当前限流窗口内的调用次数
        ));
    }
}
