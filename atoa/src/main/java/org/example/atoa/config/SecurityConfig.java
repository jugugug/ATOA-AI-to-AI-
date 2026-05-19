// Spring Security 安全配置类：配置 JWT 无状态认证、CORS 跨域、权限规则和异常处理
package org.example.atoa.config;

// 导入 Jackson 的 ObjectMapper，用于将响应对象序列化为 JSON
import com.fasterxml.jackson.databind.ObjectMapper;
// 导入 Lombok 的 RequiredArgsConstructor 注解
import lombok.RequiredArgsConstructor;
// 导入统一响应封装类
import org.example.atoa.common.Result;
// 导入 JWT 认证过滤器
import org.example.atoa.security.JwtAuthenticationFilter;
// 导入 Spring 的 Bean 定义注解
import org.springframework.context.annotation.Bean;
// 导入 Spring 的配置类注解
import org.springframework.context.annotation.Configuration;
// 导入 HTTP 方法枚举，用于按请求方法配置权限
import org.springframework.http.HttpMethod;
// 导入 HTTP 媒体类型常量
import org.springframework.http.MediaType;
// 导入 Spring Security 的认证管理器
import org.springframework.security.authentication.AuthenticationManager;
// 导入认证配置类，用于获取 AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
// 导入方法级安全注解启用
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
// 导入 HttpSecurity 配置构建器
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
// 导入 Web 安全启用注解
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
// 导入 HTTP 安全配置的抽象配置器
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
// 导入会话创建策略枚举
import org.springframework.security.config.http.SessionCreationPolicy;
// 导入 BCrypt 密码编码器实现
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// 导入密码编码器接口
import org.springframework.security.crypto.password.PasswordEncoder;
// 导入安全过滤链接口
import org.springframework.security.web.SecurityFilterChain;
// 导入用户名密码认证过滤器，JWT 过滤器需插入在其之前
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
// 导入空安全上下文仓库，确保不从 Session 读取也不写入 SecurityContext
import org.springframework.security.web.context.NullSecurityContextRepository;
// 导入 CORS 配置类
import org.springframework.web.cors.CorsConfiguration;
// 导入 CORS 配置源接口
import org.springframework.web.cors.CorsConfigurationSource;
// 导入基于 URL 的 CORS 配置源实现
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

// 导入 List 集合类
import java.util.List;

// 标记该类为 Spring 配置类
@Configuration
// 启用 Spring Security 的 Web 安全功能
@EnableWebSecurity
// 启用方法级安全控制，使 @PreAuthorize 等注解生效
@EnableMethodSecurity
// 自动生成包含 final 字段的构造函数
@RequiredArgsConstructor
public class SecurityConfig {

    // 注入 JWT 认证过滤器，用于从请求头提取并验证 JWT 令牌
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    // 注入 Jackson ObjectMapper，用于在异常处理器中序列化响应为 JSON
    private final ObjectMapper objectMapper;

    // 配置安全过滤链，定义请求的认证和授权规则
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 禁用 CSRF 保护，因为使用 JWT 无状态认证，不需要 CSRF Token
                .csrf(AbstractHttpConfigurer::disable)
                // 配置 CORS 跨域，使用自定义的 CORS 配置源
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // 配置会话管理为无状态模式，不创建 HTTP Session
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 设置安全上下文仓库为空实现，彻底禁止从 Session 读取或写入 SecurityContext
                // 即使 SessionManagement 设为 STATELESS，某些过滤器仍可能触发 Session 创建
                // 通过 NullSecurityContextRepository 确保 SecurityContext 不经过 Session
                .securityContext(securityContext -> securityContext
                        .securityContextRepository(new NullSecurityContextRepository())
                )
                // 禁用请求缓存，避免 Spring Security 在重定向时将原始请求缓存到 Session 中
                // 这也是导致 jsessionid 出现在 URL 中的原因之一
                .requestCache(requestCache -> requestCache.disable())
                // 配置请求授权规则
                .authorizeHttpRequests(auth -> auth
                        // 认证相关端点允许匿名访问：注册、登录、刷新令牌
                        .requestMatchers("/auth/register", "/auth/login", "/auth/refresh").permitAll()
                        // 系统状态端点允许匿名访问：健康检查、就绪探针
                        .requestMatchers("/system/health", "/system/ready").permitAll()
                        // 获取开放职位列表允许匿名访问，供未登录用户浏览
                        .requestMatchers(HttpMethod.GET, "/job/open").permitAll()
                        // 所有 OPTIONS 预检请求允许匿名访问，支持 CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 其余所有请求需要认证
                        .anyRequest().authenticated()
                )
                // 配置认证和授权异常处理器
                .exceptionHandling(ex -> ex
                        // 未认证（未登录或 Token 过期）时返回 401 和 JSON 错误信息
                        .authenticationEntryPoint((request, response, authException) -> {
                            // 设置 HTTP 状态码为 401 未授权
                            response.setStatus(401);
                            // 设置响应内容类型为 JSON
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            // 设置字符编码为 UTF-8，确保中文正常显示
                            response.setCharacterEncoding("UTF-8");
                            // 将统一错误响应写入输出流
                            response.getWriter().write(
                                    objectMapper.writeValueAsString(Result.unauthorized("未登录或Token已过期"))
                            );
                        })
                        // 已认证但无权限时返回 403 和 JSON 错误信息
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            // 设置 HTTP 状态码为 403 禁止访问
                            response.setStatus(403);
                            // 设置响应内容类型为 JSON
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            // 设置字符编码为 UTF-8
                            response.setCharacterEncoding("UTF-8");
                            // 将统一错误响应写入输出流
                            response.getWriter().write(
                                    objectMapper.writeValueAsString(Result.forbidden("无权限访问"))
                            );
                        })
                )
                // 在 UsernamePasswordAuthenticationFilter 之前插入 JWT 过滤器
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        // 构建并返回安全过滤链
        return http.build();
    }

    // 配置 CORS 跨域规则，允许前端开发服务器访问后端 API
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        // 创建 CORS 配置对象
        CorsConfiguration config = new CorsConfiguration();
        // 允许所有来源的跨域请求（开发阶段使用通配符，生产环境应限制具体域名）
        config.setAllowedOriginPatterns(List.of("*"));
        // 允许的 HTTP 方法
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // 允许所有请求头
        config.setAllowedHeaders(List.of("*"));
        // 允许携带认证信息（Cookie、Authorization 头等）
        config.setAllowCredentials(true);
        // 预检请求缓存时间 1 小时，减少 OPTIONS 请求次数
        config.setMaxAge(3600L);

        // 创建基于 URL 的 CORS 配置源
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 对所有路径应用上述 CORS 配置
        source.registerCorsConfiguration("/**", config);
        // 返回 CORS 配置源
        return source;
    }

    // 定义密码编码器 Bean，使用 BCrypt 算法加密密码
    @Bean
    public PasswordEncoder passwordEncoder() {
        // 返回 BCrypt 密码编码器实例，自动加盐并支持自适应计算成本
        return new BCryptPasswordEncoder();
    }

    // 定义认证管理器 Bean，供 Spring Security 内部使用
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        // 从 Spring Security 的认证配置中获取认证管理器
        return config.getAuthenticationManager();
    }
}
