// 认证控制器：提供注册、登录、令牌刷新等 REST API 端点
// 该控制器负责处理所有与用户认证相关的 HTTP 请求
// 包括用户注册、用户登录、令牌刷新、获取当前用户信息、更新用户资料等功能
package org.example.atoa.controller;

// 导入 Jakarta Validation 的 Valid 注解，用于触发请求参数的自动校验
import jakarta.validation.Valid;
// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类 Result，用于包装所有 API 的返回结果
import org.example.atoa.common.Result;
// 导入登录请求 DTO，包含用户名和密码字段
import org.example.atoa.model.dto.request.LoginRequest;
// 导入令牌刷新请求 DTO，包含 refreshToken 字段
import org.example.atoa.model.dto.request.RefreshTokenRequest;
// 导入注册请求 DTO，包含用户名、密码、邮箱、手机号、角色等字段
import org.example.atoa.model.dto.request.RegisterRequest;
// 导入更新用户资料请求 DTO，包含邮箱、手机号、头像等字段
import org.example.atoa.model.dto.request.UpdateProfileRequest;
// 导入认证响应 DTO，包含访问令牌、刷新令牌、用户信息等字段
import org.example.atoa.model.dto.response.AuthResponse;
// 导入认证服务，处理注册、登录、令牌刷新等业务逻辑
import org.example.atoa.service.AuthService;
// 导入 Spring Security 的 Authentication 接口，表示当前认证用户的信息
import org.springframework.security.core.Authentication;
// 导入 Spring Web 的 PostMapping 注解，映射 HTTP POST 请求
import org.springframework.web.bind.annotation.*;

// 使用 RestController 注解标记该类为 REST 控制器，自动将返回值序列化为 JSON
@RestController
// 使用 RequestMapping 注解定义该控制器的基础路径为 /auth
@RequestMapping("/auth")
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 认证控制器类：处理用户注册、登录、令牌刷新、获取和更新用户信息等认证相关请求
public class AuthController {

    // 认证服务实例，通过构造函数注入，处理具体的认证业务逻辑
    private final AuthService authService;

    // 用户注册接口
    // 接收注册请求参数，调用认证服务完成用户注册，返回包含令牌和用户信息的响应
    // @param request 注册请求体，包含用户名、密码、邮箱、手机号、角色等信息
    // @return Result<AuthResponse> 统一响应，包含访问令牌、刷新令牌和用户信息
    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        // 调用认证服务的 register 方法完成用户注册，返回认证响应（包含令牌和用户信息）
        return Result.success(authService.register(request));
    }

    // 用户登录接口
    // 接收登录请求参数，验证用户名和密码，返回包含令牌和用户信息的响应
    // @param request 登录请求体，包含用户名和密码
    // @return Result<AuthResponse> 统一响应，包含访问令牌、刷新令牌和用户信息
    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        // 调用认证服务的 login 方法完成用户登录验证，返回认证响应
        return Result.success(authService.login(request));
    }

    // 令牌刷新接口
    // 当访问令牌过期时，使用刷新令牌获取新的访问令牌和刷新令牌
    // @param request 刷新令牌请求体，包含 refreshToken 字段
    // @return Result<AuthResponse> 统一响应，包含新的访问令牌、刷新令牌和用户信息
    @PostMapping("/refresh")
    public Result<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        // 调用认证服务的 refreshToken 方法验证刷新令牌并生成新的令牌对
        return Result.success(authService.refreshToken(request.getRefreshToken()));
    }

    // 获取当前登录用户信息接口
    // 从 Spring Security 上下文中获取当前认证用户的信息
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @return Result<AuthResponse.UserInfo> 统一响应，包含当前用户的基本信息
    @GetMapping("/me")
    public Result<AuthResponse.UserInfo> me(Authentication authentication) {
        // 从 Authentication 对象中获取用户ID（Principal），转换为 Long 类型
        Long userId = (Long) authentication.getPrincipal();
        // 调用认证服务获取用户信息并返回
        return Result.success(authService.getCurrentUser(userId));
    }

    // 更新当前登录用户资料接口
    // 允许用户更新自己的邮箱、手机号、头像等个人资料
    // @param authentication Spring Security 自动注入的当前认证用户信息
    // @param request 更新资料请求体，包含要更新的字段（邮箱、手机号、头像）
    // @return Result<AuthResponse.UserInfo> 统一响应，包含更新后的用户信息
    @PutMapping("/me")
    public Result<AuthResponse.UserInfo> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        // 从 Authentication 对象中获取用户ID，转换为 Long 类型
        Long userId = (Long) authentication.getPrincipal();
        // 调用认证服务更新用户资料并返回更新后的用户信息
        return Result.success(authService.updateProfile(userId, request));
    }
}
