// 认证服务：处理用户注册、登录、令牌刷新等认证相关业务逻辑
// 该服务是系统认证体系的核心，负责用户注册、登录验证、令牌生成与刷新、用户信息查询与更新等操作
// 使用 Spring Security 的 PasswordEncoder 进行密码加密，JwtTokenProvider 生成和验证 JWT 令牌
package org.example.atoa.service;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入自定义业务异常类，用于抛出业务逻辑相关的异常
import org.example.atoa.common.BusinessException;
// 导入 JWT 配置类，提供令牌过期时间等配置参数
import org.example.atoa.config.JwtConfig;
// 导入登录请求 DTO，包含用户名和密码
import org.example.atoa.model.dto.request.LoginRequest;
// 导入注册请求 DTO，包含用户名、密码、邮箱、手机号、角色等
import org.example.atoa.model.dto.request.RegisterRequest;
// 导入更新用户资料请求 DTO，包含邮箱、手机号、头像等
import org.example.atoa.model.dto.request.UpdateProfileRequest;
// 导入认证响应 DTO，包含访问令牌、刷新令牌、用户信息等
import org.example.atoa.model.dto.response.AuthResponse;
// 导入用户实体类，映射数据库中的用户表
import org.example.atoa.model.entity.User;
// 导入用户角色枚举，定义 SEEKER（求职者）和 RECRUITER（招聘方）两种角色
import org.example.atoa.model.enums.UserRole;
// 导入用户数据访问接口，提供用户表的 CRUD 操作
import org.example.atoa.repository.UserRepository;
// 导入 JWT 令牌提供者，负责生成和验证 JWT 令牌
import org.example.atoa.security.JwtTokenProvider;
// 导入 Spring Security 的密码编码器接口，用于密码加密和验证
import org.springframework.security.crypto.password.PasswordEncoder;
// 导入 Spring 的 Service 注解，标记该类为业务服务组件
import org.springframework.stereotype.Service;
// 导入 Spring 的事务注解，标记方法需要在事务中执行
import org.springframework.transaction.annotation.Transactional;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 认证服务类：处理用户注册、登录、令牌刷新、用户信息管理等认证相关业务逻辑
public class AuthService {

    // 用户数据访问接口，通过构造函数注入，提供用户表的数据库操作
    private final UserRepository userRepository;
    // 密码编码器，通过构造函数注入，用于密码的加密存储和登录验证
    private final PasswordEncoder passwordEncoder;
    // JWT 令牌提供者，通过构造函数注入，负责生成和验证 JWT 访问令牌和刷新令牌
    private final JwtTokenProvider jwtTokenProvider;
    // JWT 配置类，通过构造函数注入，提供令牌过期时间等配置参数
    private final JwtConfig jwtConfig;

    // 用户注册方法
    // 验证用户名和邮箱的唯一性，创建新用户并保存到数据库，返回认证响应（包含令牌和用户信息）
    // @param request 注册请求，包含用户名、密码、邮箱、手机号、角色等
    // @return AuthResponse 认证响应，包含访问令牌、刷新令牌和用户信息
    // @throws BusinessException 如果用户名已存在或邮箱已被注册
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 检查用户名是否已存在，如果存在则抛出业务异常
        if (userRepository.existsByUsername(request.getUsername())) {
            // 抛出业务异常，提示用户名已存在
            throw new BusinessException("用户名已存在");
        }
        // 检查邮箱是否已被注册（仅当邮箱不为空时检查）
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && userRepository.existsByEmail(request.getEmail())) {
            // 抛出业务异常，提示邮箱已被注册
            throw new BusinessException("邮箱已被注册");
        }

        // 使用 Builder 模式构建用户实体对象
        User user = User.builder()
                // 设置用户名
                .username(request.getUsername())
                // 使用密码编码器加密密码后存储，确保密码不以明文保存
                .password(passwordEncoder.encode(request.getPassword()))
                // 设置邮箱（可为空）
                .email(request.getEmail())
                // 设置手机号（可为空）
                .phone(request.getPhone())
                // 将字符串角色转换为 UserRole 枚举值
                .role(UserRole.valueOf(request.getRole()))
                // 设置用户状态为1（正常），新注册用户默认为正常状态
                .status(1)
                // 完成构建
                .build();

        // 将用户实体保存到数据库，返回包含自增ID的持久化用户对象
        user = userRepository.save(user);
        // 记录用户注册成功的日志，包含用户ID、用户名和角色
        log.info("User registered: id={}, username={}, role={}", user.getId(), user.getUsername(), user.getRole());

        // 调用生成认证响应的方法，生成令牌和用户信息并返回
        return generateAuthResponse(user);
    }

    // 用户登录方法
    // 验证用户名和密码，检查账号状态，返回认证响应（包含令牌和用户信息）
    // @param request 登录请求，包含用户名和密码
    // @return AuthResponse 认证响应，包含访问令牌、刷新令牌和用户信息
    // @throws BusinessException 如果用户名不存在、密码错误或账号被禁用
    public AuthResponse login(LoginRequest request) {
        // 根据用户名查询用户，如果不存在则抛出业务异常
        User user = userRepository.findByUsername(request.getUsername())
                // 用户不存在时抛出业务异常，提示"用户名或密码错误"（不明确提示是用户名不存在，防止信息泄露）
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));

        // 使用密码编码器验证密码是否匹配，如果不匹配则抛出业务异常
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            // 密码不匹配，抛出业务异常，提示"用户名或密码错误"
            throw new BusinessException("用户名或密码错误");
        }

        // 检查用户状态是否为正常（1），如果不正常则抛出业务异常
        if (user.getStatus() != 1) {
            // 用户状态异常，抛出业务异常，提示账号已被禁用
            throw new BusinessException("账号已被禁用");
        }

        // 记录用户登录成功的日志，包含用户ID和用户名
        log.info("User logged in: id={}, username={}", user.getId(), user.getUsername());
        // 调用生成认证响应的方法，生成令牌和用户信息并返回
        return generateAuthResponse(user);
    }

    // 刷新令牌方法
    // 验证刷新令牌的有效性，检查令牌类型，生成新的令牌对
    // @param refreshToken 刷新令牌字符串
    // @return AuthResponse 认证响应，包含新的访问令牌、刷新令牌和用户信息
    // @throws BusinessException 如果刷新令牌无效、已过期或类型不正确
    public AuthResponse refreshToken(String refreshToken) {
        // 验证刷新令牌的有效性（签名和过期时间），如果无效则抛出业务异常
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            // 令牌无效或已过期，抛出401状态码的业务异常
            throw new BusinessException(401, "refreshToken无效或已过期");
        }

        // 解析刷新令牌的 Claims（声明信息），获取令牌中的自定义字段
        var claims = jwtTokenProvider.parseToken(refreshToken);
        // 从 Claims 中获取令牌类型字段
        String type = claims.get("type", String.class);
        // 检查令牌类型是否为"refresh"，如果不是则抛出业务异常
        if (!"refresh".equals(type)) {
            // 令牌类型不是刷新令牌，抛出401状态码的业务异常
            throw new BusinessException(401, "不是有效的refreshToken");
        }

        // 从 Claims 中获取用户ID（Subject字段），转换为 Long 类型
        Long userId = Long.parseLong(claims.getSubject());
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 调用生成认证响应的方法，生成新的令牌对和用户信息并返回
        return generateAuthResponse(user);
    }

    // 获取当前用户信息方法
    // 根据用户ID查询用户的基本信息，转换为 UserInfo DTO 返回
    // @param userId 用户ID
    // @return AuthResponse.UserInfo 用户信息 DTO
    // @throws BusinessException 如果用户不存在
    public AuthResponse.UserInfo getCurrentUser(Long userId) {
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));
        // 调用转换方法将用户实体转换为 UserInfo DTO 并返回
        return toUserInfo(user);
    }

    // 更新用户资料方法
    // 允许用户更新邮箱、手机号、头像等个人资料，支持部分更新
    // @param userId 用户ID
    // @param request 更新资料请求，包含要更新的字段（null字段表示不更新）
    // @return AuthResponse.UserInfo 更新后的用户信息 DTO
    // @throws BusinessException 如果用户不存在或邮箱已被其他用户使用
    @Transactional
    public AuthResponse.UserInfo updateProfile(Long userId, UpdateProfileRequest request) {
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 如果请求中包含邮箱更新
        if (request.getEmail() != null) {
            // 检查新邮箱是否与当前邮箱不同，且是否已被其他用户使用
            if (!request.getEmail().equals(user.getEmail())
                    && userRepository.existsByEmail(request.getEmail())) {
                // 邮箱已被其他用户使用，抛出业务异常
                throw new BusinessException("邮箱已被使用");
            }
            // 更新用户邮箱
            user.setEmail(request.getEmail());
        }
        // 如果请求中包含手机号更新
        if (request.getPhone() != null) {
            // 更新用户手机号
            user.setPhone(request.getPhone());
        }
        // 如果请求中包含头像更新
        if (request.getAvatar() != null) {
            // 更新用户头像URL
            user.setAvatar(request.getAvatar());
        }

        // 将更新后的用户实体保存到数据库，返回持久化对象
        user = userRepository.save(user);
        // 调用转换方法将更新后的用户实体转换为 UserInfo DTO 并返回
        return toUserInfo(user);
    }

    // 生成认证响应的私有方法
    // 根据用户信息生成访问令牌、刷新令牌，构建完整的认证响应对象
    // @param user 用户实体对象
    // @return AuthResponse 认证响应，包含访问令牌、刷新令牌、过期时间和用户信息
    private AuthResponse generateAuthResponse(User user) {
        // 调用 JwtTokenProvider 生成访问令牌，包含用户ID、用户名和角色信息
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        // 调用 JwtTokenProvider 生成刷新令牌，仅包含用户ID
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // 使用 Builder 模式构建认证响应对象
        return AuthResponse.builder()
                // 设置访问令牌
                .accessToken(accessToken)
                // 设置刷新令牌
                .refreshToken(refreshToken)
                // 设置访问令牌的过期时间（秒），将毫秒转换为秒
                .expiresIn(jwtConfig.getAccessTokenExpiration() / 1000)
                // 设置用户信息
                .user(toUserInfo(user))
                // 完成构建
                .build();
    }

    // 将用户实体转换为 UserInfo DTO 的私有方法
    // 提取用户的关键信息，构建用于返回给前端的用户信息对象
    // @param user 用户实体对象
    // @return AuthResponse.UserInfo 用户信息 DTO，包含ID、用户名、邮箱、手机号、角色和头像
    private AuthResponse.UserInfo toUserInfo(User user) {
        // 使用 Builder 模式构建用户信息 DTO
        return AuthResponse.UserInfo.builder()
                // 设置用户ID
                .id(user.getId())
                // 设置用户名
                .username(user.getUsername())
                // 设置邮箱
                .email(user.getEmail())
                // 设置手机号
                .phone(user.getPhone())
                // 设置用户角色
                .role(user.getRole())
                // 设置头像URL
                .avatar(user.getAvatar())
                // 完成构建
                .build();
    }
}
