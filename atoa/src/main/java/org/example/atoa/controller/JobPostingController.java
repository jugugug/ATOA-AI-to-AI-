// 职位控制器：提供职位的 CRUD、AI 开关等 REST API 端点
// 该控制器负责处理所有与职位管理相关的 HTTP 请求
// 包括创建职位、查询职位、更新职位、删除职位、切换AI匹配开关等功能
// 大部分写操作仅限招聘方（RECRUITER）角色访问
package org.example.atoa.controller;

// 导入 Jakarta Validation 的 Valid 注解，用于触发请求参数的自动校验
import jakarta.validation.Valid;
// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类 Result，用于包装所有 API 的返回结果
import org.example.atoa.common.Result;
// 导入职位创建请求 DTO，包含职位的各项信息
import org.example.atoa.model.dto.request.JobPostingCreateRequest;
// 导入职位更新请求 DTO，包含可更新的职位字段
import org.example.atoa.model.dto.request.JobPostingUpdateRequest;
// 导入职位响应 DTO，包含返回给前端的职位信息
import org.example.atoa.model.dto.response.JobPostingResponse;
// 导入职位服务，处理职位相关的业务逻辑
import org.example.atoa.service.JobPostingService;
// 导入 Spring Security 的 PreAuthorize 注解，用于方法级别的权限控制
import org.springframework.security.access.prepost.PreAuthorize;
// 导入 Spring Security 的 Authentication 接口，表示当前认证用户的信息
import org.springframework.security.core.Authentication;
// 导入 Spring Web 的注解，包括 RequestMapping、GetMapping、PostMapping 等
import org.springframework.web.bind.annotation.*;

// 导入 List 集合类，用于返回职位列表
import java.util.List;

// 使用 RestController 注解标记该类为 REST 控制器
@RestController
// 使用 RequestMapping 注解定义该控制器的基础路径为 /job
@RequestMapping("/job")
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 职位控制器类：处理职位的创建、查询、更新、删除和AI开关等请求
public class JobPostingController {

    // 职位服务实例，通过构造函数注入，处理职位相关的业务逻辑
    private final JobPostingService jobPostingService;

    // 创建职位接口
    // 仅招聘方（RECRUITER）角色可访问，创建新的职位信息
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param request 职位创建请求体，包含职位标题、公司名称、薪资范围等信息
    // @return Result<JobPostingResponse> 统一响应，包含创建的职位信息
    @PostMapping
    // 使用 PreAuthorize 注解限制只有 RECRUITER 角色才能访问此接口
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<JobPostingResponse> createJobPosting(
            Authentication authentication,
            @Valid @RequestBody JobPostingCreateRequest request) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用职位服务创建职位并返回职位响应
        return Result.success(jobPostingService.createJobPosting(userId, request));
    }

    // 根据职位ID获取职位详情接口
    // 所有已认证用户均可访问，根据职位ID查询单个职位的详细信息
    // @param jobId 职位ID，作为路径变量
    // @return Result<JobPostingResponse> 统一响应，包含职位详细信息
    @GetMapping("/{jobId}")
    public Result<JobPostingResponse> getJobPosting(@PathVariable Long jobId) {
        // 调用职位服务根据ID查询职位并返回
        return Result.success(jobPostingService.getJobPostingById(jobId));
    }

    // 获取当前招聘方发布的所有职位接口
    // 仅招聘方（RECRUITER）角色可访问，返回当前用户发布的所有职位列表
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @return Result<List<JobPostingResponse>> 统一响应，包含当前用户发布的职位列表
    @GetMapping("/my")
    // 使用 PreAuthorize 注解限制只有 RECRUITER 角色才能访问此接口
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<List<JobPostingResponse>> getMyJobPostings(Authentication authentication) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用职位服务查询当前用户发布的所有职位并返回
        return Result.success(jobPostingService.getMyJobPostings(userId));
    }

    // 获取所有开放状态的职位列表接口
    // 所有已认证用户均可访问，返回所有状态为 OPEN 的职位列表
    // @return Result<List<JobPostingResponse>> 统一响应，包含所有开放职位列表
    @GetMapping("/open")
    public Result<List<JobPostingResponse>> getOpenJobPostings() {
        // 调用职位服务查询所有开放状态的职位并返回
        return Result.success(jobPostingService.getOpenJobPostings());
    }

    // 更新职位信息接口
    // 仅招聘方（RECRUITER）角色可访问，更新指定职位的部分或全部信息
    // 只能更新自己发布的职位，否则会抛出权限异常
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param jobId 要更新的职位ID，作为路径变量
    // @param request 职位更新请求体，包含要更新的字段（null字段表示不更新）
    // @return Result<JobPostingResponse> 统一响应，包含更新后的职位信息
    @PutMapping("/{jobId}")
    // 使用 PreAuthorize 注解限制只有 RECRUITER 角色才能访问此接口
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<JobPostingResponse> updateJobPosting(
            Authentication authentication,
            @PathVariable Long jobId,
            @Valid @RequestBody JobPostingUpdateRequest request) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用职位服务更新职位信息并返回更新后的职位响应
        return Result.success(jobPostingService.updateJobPosting(userId, jobId, request));
    }

    // 删除职位接口
    // 仅招聘方（RECRUITER）角色可访问，删除指定的职位
    // 只能删除自己发布的职位，否则会抛出权限异常
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param jobId 要删除的职位ID，作为路径变量
    // @return Result<Void> 统一响应，无返回数据
    @DeleteMapping("/{jobId}")
    // 使用 PreAuthorize 注解限制只有 RECRUITER 角色才能访问此接口
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<Void> deleteJobPosting(
            Authentication authentication,
            @PathVariable Long jobId) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用职位服务删除指定职位
        jobPostingService.deleteJobPosting(userId, jobId);
        // 返回成功响应，无数据
        return Result.success();
    }

    // 切换职位AI匹配开关接口
    // 仅招聘方（RECRUITER）角色可访问，开启或关闭指定职位的AI自动匹配功能
    // 只能操作自己发布的职位，否则会抛出权限异常
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param jobId 要切换AI开关的职位ID，作为路径变量
    // @param enabled AI开关状态，true为开启，false为关闭，通过请求参数传入
    // @return Result<Void> 统一响应，无返回数据
    @PutMapping("/{jobId}/ai-toggle")
    // 使用 PreAuthorize 注解限制只有 RECRUITER 角色才能访问此接口
    @PreAuthorize("hasRole('RECRUITER')")
    public Result<Void> toggleAiEnabled(
            Authentication authentication,
            @PathVariable Long jobId,
            @RequestParam Boolean enabled) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用职位服务切换AI匹配开关
        jobPostingService.toggleAiEnabled(userId, jobId, enabled);
        // 返回成功响应，无数据
        return Result.success();
    }
}
