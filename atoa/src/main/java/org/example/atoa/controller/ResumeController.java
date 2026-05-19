// 简历控制器：提供简历的 CRUD、AI 解析、AI 开关等 REST API 端点
// 该控制器负责处理所有与简历管理相关的 HTTP 请求
// 包括创建简历、查询简历、更新简历、AI解析简历文本、切换AI匹配开关等功能
// 大部分操作仅限求职者（SEEKER）角色访问
package org.example.atoa.controller;

// 导入 Jakarta Validation 的 Valid 注解，用于触发请求参数的自动校验
import jakarta.validation.Valid;
// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类 Result，用于包装所有 API 的返回结果
import org.example.atoa.common.Result;
// 导入简历创建请求 DTO，包含简历的各项信息
import org.example.atoa.model.dto.request.ResumeCreateRequest;
// 导入简历更新请求 DTO，包含可更新的简历字段
import org.example.atoa.model.dto.request.ResumeUpdateRequest;
// 导入简历响应 DTO，包含返回给前端的简历信息
import org.example.atoa.model.dto.response.ResumeResponse;
// 导入简历服务，处理简历相关的业务逻辑
import org.example.atoa.service.ResumeService;
import org.example.atoa.service.FileStorageService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// 使用 RestController 注解标记该类为 REST 控制器
@RestController
// 使用 RequestMapping 注解定义该控制器的基础路径为 /resume
@RequestMapping("/resume")
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 简历控制器类：处理简历的创建、查询、更新、AI解析和AI开关等请求
public class ResumeController {

    private final ResumeService resumeService;
    private final FileStorageService fileStorageService;

    @PostMapping("/upload-parse")
    @PreAuthorize("hasRole('SEEKER')")
    public Result<ResumeResponse> uploadAndParseResume(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) {
        Long userId = (Long) authentication.getPrincipal();
        String fileUrl = fileStorageService.storeFile(file, userId);
        String rawText = resumeService.extractTextFromFile(file);
        ResumeResponse response = resumeService.parseResume(userId, rawText);
        return Result.success(response);
    }

    // 创建简历接口
    // 仅求职者（SEEKER）角色可访问，创建新的简历信息
    // 每个用户只能创建一份简历，重复创建会抛出业务异常
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param request 简历创建请求体，包含姓名、年龄、学历、技能等信息
    // @return Result<ResumeResponse> 统一响应，包含创建的简历信息
    @PostMapping
    // 使用 PreAuthorize 注解限制只有 SEEKER 角色才能访问此接口
    @PreAuthorize("hasRole('SEEKER')")
    public Result<ResumeResponse> createResume(
            Authentication authentication,
            @Valid @RequestBody ResumeCreateRequest request) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用简历服务创建简历并返回简历响应
        return Result.success(resumeService.createResume(userId, request));
    }

    // 获取当前用户的简历接口
    // 仅求职者（SEEKER）角色可访问，返回当前登录用户的简历信息
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @return Result<List<ResumeResponse>> 统一响应，包含当前用户的简历列表（不脱敏）
    @GetMapping("/me")
    // 使用 PreAuthorize 注解限制只有 SEEKER 角色才能访问此接口
    @PreAuthorize("hasRole('SEEKER')")
    public Result<java.util.List<ResumeResponse>> getMyResume(Authentication authentication) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用简历服务查询当前用户的简历列表（不脱敏）并返回
        return Result.success(resumeService.getMyResumes(userId));
    }

    // 根据简历ID获取简历详情接口
    // 所有已认证用户均可访问
    // @param resumeId 简历ID，作为路径变量
    // @return Result<ResumeResponse> 统一响应，包含简历信息
    @GetMapping("/{resumeId}")
    public Result<ResumeResponse> getResumeById(@PathVariable Long resumeId) {
        // 调用简历服务根据ID查询简历并返回
        return Result.success(resumeService.getResumeById(resumeId));
    }

    // 更新简历信息接口
    // 仅求职者（SEEKER）角色可访问，更新指定简历的信息
    // 只更新请求体中非 null 的字段，null 字段保持原值不变
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param resumeId 简历ID，作为路径变量
    // @param request 简历更新请求体，包含要更新的字段（null字段表示不更新）
    // @return Result<ResumeResponse> 统一响应，包含更新后的简历信息
    @PutMapping("/{resumeId}")
    // 使用 PreAuthorize 注解限制只有 SEEKER 角色才能访问此接口
    @PreAuthorize("hasRole('SEEKER')")
    public Result<ResumeResponse> updateResume(
            Authentication authentication,
            @PathVariable Long resumeId,
            @Valid @RequestBody ResumeUpdateRequest request) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用简历服务更新简历信息并返回更新后的简历响应
        return Result.success(resumeService.updateResume(userId, resumeId, request));
    }

    // AI解析简历文本接口
    // 仅求职者（SEEKER）角色可访问，使用 AI + 正则混合方式解析原始简历文本
    // 正则提取结构化数据（手机号、邮箱、年龄等），AI提取非结构化数据（技能、经验等）
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param rawText 原始简历文本内容，作为请求体传入
    // @return Result<ResumeResponse> 统一响应，包含解析后的简历信息
    @PostMapping("/parse")
    // 使用 PreAuthorize 注解限制只有 SEEKER 角色才能访问此接口
    @PreAuthorize("hasRole('SEEKER')")
    public Result<ResumeResponse> parseResume(
            Authentication authentication,
            @RequestBody String rawText) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用简历服务使用 AI + 正则混合方式解析简历文本并返回
        return Result.success(resumeService.parseResume(userId, rawText));
    }

    // 切换简历AI匹配开关接口
    // 仅求职者（SEEKER）角色可访问，开启或关闭指定简历的AI自动匹配功能
    // 关闭后，该简历将不会参与AI自动匹配
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param resumeId 简历ID，作为路径变量
    // @param enabled AI开关状态，true为开启，false为关闭，通过请求参数传入
    // @return Result<Void> 统一响应，无返回数据
    @PutMapping("/{resumeId}/ai-toggle")
    // 使用 PreAuthorize 注解限制只有 SEEKER 角色才能访问此接口
    @PreAuthorize("hasRole('SEEKER')")
    public Result<Void> toggleAiEnabled(
            Authentication authentication,
            @PathVariable Long resumeId,
            @RequestParam Boolean enabled) {
        // 从 Authentication 对象中获取当前用户ID
        Long userId = (Long) authentication.getPrincipal();
        // 调用简历服务切换AI匹配开关
        resumeService.toggleAiEnabled(userId, resumeId, enabled);
        // 返回成功响应，无数据
        return Result.success();
    }
}
