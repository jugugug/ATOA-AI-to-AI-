// JWT 认证过滤器：从 HTTP 请求头中提取 JWT 令牌，验证后设置 Spring Security 认证上下文
package org.example.atoa.security;

// 导入 Servlet 过滤器链接口，用于将请求传递给下一个过滤器
import jakarta.servlet.FilterChain;
// 导入 Servlet 异常类
import jakarta.servlet.ServletException;
// 导入 HTTP 请求对象，用于读取请求头中的令牌
import jakarta.servlet.http.HttpServletRequest;
// 导入 HTTP 响应对象
import jakarta.servlet.http.HttpServletResponse;
// 导入 Lombok 的 RequiredArgsConstructor 注解
import lombok.RequiredArgsConstructor;
// 导入 Slf4j 日志注解，自动生成 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入用户角色枚举，用于从令牌声明中解析角色
import org.example.atoa.model.enums.UserRole;
// 导入 Spring Security 的用户名密码认证令牌，用于封装认证信息
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
// 导入 Spring Security 的简单授权实现类，表示一个角色权限
import org.springframework.security.core.authority.SimpleGrantedAuthority;
// 导入 Spring Security 的安全上下文持有者，用于存储当前请求的认证信息
import org.springframework.security.core.context.SecurityContextHolder;
// 导入 Spring 的组件注解
import org.springframework.stereotype.Component;
// 导入 Spring 的字符串工具类，用于判断字符串是否非空
import org.springframework.util.StringUtils;
// 导入 Spring 的一次性过滤器基类，确保每个请求只过滤一次
import org.springframework.web.filter.OncePerRequestFilter;

// 导入 IO 异常类
import java.io.IOException;
// 导入 List 集合类，用于构建权限列表
import java.util.List;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 注册为 Spring 组件
@Component
// 自动生成包含 final 字段的构造函数
@RequiredArgsConstructor
// JWT 认证过滤器类，继承 OncePerRequestFilter 确保每个请求只执行一次过滤逻辑
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // 注入 JWT 令牌提供者，用于解析和验证令牌
    private final JwtTokenProvider jwtTokenProvider;

    // 核心过滤方法，在每个 HTTP 请求到达控制器之前执行
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 从请求头中提取 JWT 令牌
        String token = extractToken(request);

        // 检查令牌是否存在且有效（非空文本 + 签名正确 + 未过期）
        if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
            try {
                // 解析令牌获取所有声明信息
                var claims = jwtTokenProvider.parseToken(token);
                // 从声明的 subject 字段提取用户 ID
                Long userId = Long.parseLong(claims.getSubject());
                // 从自定义声明中提取用户名
                String username = claims.get("username", String.class);
                // 从自定义声明中提取角色字符串
                String roleStr = claims.get("role", String.class);
                // 将角色字符串转换为枚举值
                UserRole role = UserRole.valueOf(roleStr);

                // 构建 Spring Security 的权限列表，添加 ROLE_ 前缀的角色权限
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
                // 创建用户名密码认证令牌，principal 为用户ID，credentials 为 null（已认证），authorities 为权限列表
                var authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                // 将用户名作为认证详情存储，方便后续业务代码获取
                authentication.setDetails(username);

                // 将认证信息设置到 Spring Security 的安全上下文中，后续过滤器和管理器可直接使用
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception e) {
                // 令牌解析失败时记录警告日志，但不阻止请求继续（由后续授权检查决定是否拒绝）
                log.warn("JWT authentication failed: {}", e.getMessage());
            }
        }

        // 将请求传递给过滤器链中的下一个过滤器或目标控制器
        filterChain.doFilter(request, response);
    }

    // 从 HTTP 请求的 Authorization 头中提取 Bearer 令牌
    private String extractToken(HttpServletRequest request) {
        // 获取 Authorization 请求头的值
        String bearerToken = request.getHeader("Authorization");
        // 检查头值是否存在且以 "Bearer " 开头（注意 Bearer 后有空格）
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            // 截取 "Bearer " 之后的部分即为令牌字符串（跳过前7个字符）
            return bearerToken.substring(7);
        }
        // 不符合 Bearer 格式或头不存在，返回 null
        return null;
    }
}
