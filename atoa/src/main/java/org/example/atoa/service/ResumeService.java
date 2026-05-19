// 简历服务：处理简历的创建、更新、删除、查询和AI解析等业务逻辑
// 该服务是简历管理的核心业务层，负责简历的完整生命周期管理
// 包括创建简历（仅求职者）、查询简历、更新简历、删除简历、AI解析简历等操作
// 同时管理简历的脱敏状态和AI匹配开关
package org.example.atoa.service;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入自定义业务异常类
import org.example.atoa.common.BusinessException;
// 导入简历创建请求 DTO
import org.example.atoa.model.dto.request.ResumeCreateRequest;
// 导入简历更新请求 DTO
import org.example.atoa.model.dto.request.ResumeUpdateRequest;
// 导入简历响应 DTO
import org.example.atoa.model.dto.response.ResumeResponse;
// 导入简历实体类
import org.example.atoa.model.entity.Resume;
import org.example.atoa.model.entity.User;
import org.example.atoa.model.enums.UserRole;
import org.example.atoa.repository.ResumeRepository;
import org.example.atoa.repository.UserRepository;
import org.example.atoa.util.DesensitizationUtil;
import org.example.atoa.common.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.apache.tika.Tika;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数
@RequiredArgsConstructor
// 简历服务类：处理简历的创建、查询、更新、删除和AI解析等业务逻辑
public class ResumeService {

    // 简历数据访问接口，通过构造函数注入
    private final ResumeRepository resumeRepository;
    // 用户数据访问接口，通过构造函数注入
    private final UserRepository userRepository;
    // 简历解析服务，通过构造函数注入，用于 AI + 正则混合解析简历
    private final ResumeParseService resumeParseService;

    // 创建简历方法
    // 验证用户角色为求职者，创建新简历并保存到数据库
    // @param userId 用户ID，必须是求职者角色
    // @param request 简历创建请求，包含简历的各项信息
    // @return ResumeResponse 简历响应 DTO
    // @throws BusinessException 如果用户不存在、不是求职者角色
    @Transactional
    public ResumeResponse createResume(Long userId, ResumeCreateRequest request) {
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 验证用户角色是否为求职者，如果不是则抛出业务异常
        if (user.getRole() != UserRole.SEEKER) {
            // 非求职者角色，抛出业务异常
            throw new BusinessException("仅求职者可以创建简历");
        }

        // 使用 Builder 模式构建简历实体对象
        Resume resume = Resume.builder()
                // 设置简历所属用户（求职者）
                .user(user)
                // 设置姓名
                .name(request.getName())
                // 设置手机号
                .phone(request.getPhone())
                // 设置邮箱
                .email(request.getEmail())
                // 设置年龄
                .age(request.getAge())
                // 设置学历
                .education(request.getEducation())
                // 设置院校
                .university(request.getUniversity())
                // 设置工作年限
                .yearsOfExperience(request.getYearsOfExperience())
                // 设置技能
                .skills(request.getSkills())
                // 设置经验
                .experience(request.getExperience())
                // 设置期望薪资
                .expectedSalary(request.getExpectedSalary())
                // 设置期望职位
                .expectedPosition(request.getExpectedPosition())
                // 设置自我总结
                .selfSummary(request.getSelfSummary())
                // 设置AI匹配开关，如果请求中未指定则默认为 false
                .isAiEnabled(request.getIsAiEnabled() != null ? request.getIsAiEnabled() : false)
                // 完成构建
                .build();

        // 将简历实体保存到数据库，返回包含自增ID的持久化对象
        resume = resumeRepository.save(resume);
        // 记录简历创建成功的日志
        log.info("Resume created: id={}, userId={}", resume.getId(), userId);

        // 调用转换方法将简历实体转换为响应 DTO 并返回
        return toResponse(resume);
    }

    // AI解析简历方法
    // 使用 AI + 正则混合方式解析原始简历文本，创建并保存简历
    // 正则提取手机号、邮箱、年龄等强结构化数据
    // AI 提取姓名、学历、院校、技能、经验等非结构化数据
    // @param userId 用户ID，必须是求职者角色
    // @param rawText 原始简历文本内容
    // @return ResumeResponse 解析后的简历响应 DTO
    // @throws BusinessException 如果用户不存在、不是求职者角色
    @Transactional
    public ResumeResponse parseResume(Long userId, String rawText) {
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 验证用户角色是否为求职者，如果不是则抛出业务异常
        if (user.getRole() != UserRole.SEEKER) {
            // 非求职者角色，抛出业务异常
            throw new BusinessException("仅求职者可以创建简历");
        }

        // 调用简历解析服务使用 AI + 正则混合方式解析简历文本
        ResumeResponse parsed = resumeParseService.parseResumeText(rawText);

        // 使用 Builder 模式构建简历实体对象，将解析结果映射到实体字段
        Resume resume = Resume.builder()
                // 设置简历所属用户（求职者）
                .user(user)
                // 设置姓名（AI 提取）
                .name(parsed.getName())
                // 设置手机号（正则提取）
                .phone(parsed.getPhone())
                // 设置邮箱（正则提取）
                .email(parsed.getEmail())
                // 设置年龄（正则提取）
                .age(parsed.getAge())
                // 设置学历（AI 提取）
                .education(parsed.getEducation())
                // 设置院校（AI 提取）
                .university(parsed.getUniversity())
                // 设置工作年限（暂无提取逻辑，设为 null）
                .yearsOfExperience(null)
                // 设置技能（AI 提取）
                .skills(parsed.getSkills())
                // 设置经验（AI 提取）
                .experience(parsed.getExperience())
                // 设置期望薪资（AI 提取）
                .expectedSalary(parsed.getExpectedSalary())
                // 设置期望职位（AI 提取）
                .expectedPosition(parsed.getExpectedPosition())
                // 设置自我总结（AI 提取）
                .selfSummary(parsed.getSelfSummary())
                // AI 解析的简历默认开启 AI 匹配
                .isAiEnabled(true)
                // 完成构建
                .build();

        // 将简历实体保存到数据库
        resume = resumeRepository.save(resume);
        // 记录简历AI解析创建成功的日志
        log.info("Resume created via AI parsing: id={}, userId={}", resume.getId(), userId);

        // 调用转换方法将简历实体转换为响应 DTO 并返回
        return toResponse(resume);
    }

    // 根据简历ID查询简历方法
    // @param resumeId 简历ID
    // @return ResumeResponse 简历响应 DTO
    // @throws BusinessException 如果简历不存在
    public ResumeResponse getResumeById(Long resumeId) {
        // 根据简历ID查询简历，如果不存在则抛出业务异常
        Resume resume = resumeRepository.findById(resumeId)
                // 简历不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("简历不存在"));
        // 调用转换方法将简历实体转换为响应 DTO 并返回
        return toResponse(resume);
    }

    // 查询当前用户的所有简历方法
    // @param userId 用户ID
    // @return List<ResumeResponse> 简历响应 DTO 列表
    public List<ResumeResponse> getMyResumes(Long userId) {
        // 根据用户ID查询所有简历，将每个简历实体转换为响应 DTO，收集为列表返回
        return resumeRepository.findByUserId(userId).stream()
                // 对每个简历实体调用 toResponse 方法进行转换
                .map(this::toResponse)
                // 将流收集为不可变列表
                .toList();
    }

    // 更新简历信息方法
    // 验证操作权限（只能更新自己的简历），支持部分更新（null字段不更新）
    // @param userId 用户ID，用于验证操作权限
    // @param resumeId 简历ID
    // @param request 简历更新请求，包含要更新的字段
    // @return ResumeResponse 更新后的简历响应 DTO
    // @throws BusinessException 如果简历不存在或无权修改
    @Transactional
    public ResumeResponse updateResume(Long userId, Long resumeId, ResumeUpdateRequest request) {
        // 根据简历ID查询简历，如果不存在则抛出业务异常
        Resume resume = resumeRepository.findById(resumeId)
                // 简历不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("简历不存在"));

        // 验证当前用户是否为简历的拥有者，如果不是则抛出权限异常
        if (!resume.getUser().getId().equals(userId)) {
            // 非简历拥有者，抛出业务异常
            throw new BusinessException("无权修改此简历");
        }

        // 以下为部分更新逻辑：仅更新请求中非 null 的字段
        // 如果请求中包含姓名更新
        if (request.getName() != null) resume.setName(request.getName());
        // 如果请求中包含手机号更新
        if (request.getPhone() != null) resume.setPhone(request.getPhone());
        // 如果请求中包含邮箱更新
        if (request.getEmail() != null) resume.setEmail(request.getEmail());
        // 如果请求中包含年龄更新
        if (request.getAge() != null) resume.setAge(request.getAge());
        // 如果请求中包含学历更新
        if (request.getEducation() != null) resume.setEducation(request.getEducation());
        // 如果请求中包含院校更新
        if (request.getUniversity() != null) resume.setUniversity(request.getUniversity());
        // 如果请求中包含工作年限更新
        if (request.getYearsOfExperience() != null) resume.setYearsOfExperience(request.getYearsOfExperience());
        // 如果请求中包含技能更新
        if (request.getSkills() != null) resume.setSkills(request.getSkills());
        // 如果请求中包含经验更新
        if (request.getExperience() != null) resume.setExperience(request.getExperience());
        // 如果请求中包含期望薪资更新
        if (request.getExpectedSalary() != null) resume.setExpectedSalary(request.getExpectedSalary());
        // 如果请求中包含期望职位更新
        if (request.getExpectedPosition() != null) resume.setExpectedPosition(request.getExpectedPosition());
        // 如果请求中包含自我总结更新
        if (request.getSelfSummary() != null) resume.setSelfSummary(request.getSelfSummary());
        // 如果请求中包含AI开关更新
        if (request.getIsAiEnabled() != null) resume.setIsAiEnabled(request.getIsAiEnabled());

        // 将更新后的简历实体保存到数据库
        resume = resumeRepository.save(resume);
        // 记录简历更新成功的日志
        log.info("Resume updated: id={}", resume.getId());

        // 调用转换方法将更新后的简历实体转换为响应 DTO 并返回
        return toResponse(resume);
    }

    // 删除简历方法
    // 验证操作权限（只能删除自己的简历），从数据库中删除简历记录
    // @param userId 用户ID，用于验证操作权限
    // @param resumeId 简历ID
    // @throws BusinessException 如果简历不存在或无权删除
    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        // 根据简历ID查询简历，如果不存在则抛出业务异常
        Resume resume = resumeRepository.findById(resumeId)
                // 简历不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("简历不存在"));

        // 验证当前用户是否为简历的拥有者，如果不是则抛出权限异常
        if (!resume.getUser().getId().equals(userId)) {
            // 非简历拥有者，抛出业务异常
            throw new BusinessException("无权删除此简历");
        }

        // 从数据库中删除简历记录
        resumeRepository.delete(resume);
        // 记录简历删除成功的日志
        log.info("Resume deleted: id={}", resumeId);
    }

    // 切换简历AI匹配开关方法
    // 验证操作权限（只能操作自己的简历），更新简历的AI匹配开关状态
    // @param userId 用户ID，用于验证操作权限
    // @param resumeId 简历ID
    // @param enabled AI开关状态，true为开启，false为关闭
    // @throws BusinessException 如果简历不存在或无权操作
    @Transactional
    public void toggleAiEnabled(Long userId, Long resumeId, Boolean enabled) {
        // 根据简历ID查询简历，如果不存在则抛出业务异常
        Resume resume = resumeRepository.findById(resumeId)
                // 简历不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("简历不存在"));

        // 验证当前用户是否为简历的拥有者，如果不是则抛出权限异常
        if (!resume.getUser().getId().equals(userId)) {
            // 非简历拥有者，抛出业务异常
            throw new BusinessException("无权操作此简历");
        }

        // 更新简历的AI匹配开关状态
        resume.setIsAiEnabled(enabled);
        // 将更新后的简历实体保存到数据库
        resumeRepository.save(resume);
        // 记录AI开关切换成功的日志
        log.info("Resume AI status toggled: id={}, enabled={}", resumeId, enabled);
    }

    // 将简历实体转换为响应 DTO 的私有方法
    // 提取简历的关键信息，构建用于返回给前端的简历响应对象
    // @param resume 简历实体对象
    // @return ResumeResponse 简历响应 DTO
    private ResumeResponse toResponse(Resume resume) {
        // 使用 Builder 模式构建简历响应 DTO
        return ResumeResponse.builder()
                // 设置简历ID
                .id(resume.getId())
                // 设置简历所属用户ID
                .userId(resume.getUser().getId())
                // 设置姓名
                .name(resume.getName())
                // 设置手机号
                .phone(resume.getPhone())
                // 设置邮箱
                .email(resume.getEmail())
                // 设置年龄
                .age(resume.getAge())
                // 设置学历
                .education(resume.getEducation())
                // 设置院校
                .university(resume.getUniversity())
                // 设置工作年限
                .yearsOfExperience(resume.getYearsOfExperience())
                // 设置技能
                .skills(resume.getSkills())
                // 设置经验
                .experience(resume.getExperience())
                // 设置期望薪资
                .expectedSalary(resume.getExpectedSalary())
                // 设置期望职位
                .expectedPosition(resume.getExpectedPosition())
                // 设置自我总结
                .selfSummary(resume.getSelfSummary())
                // 设置AI匹配开关状态
                .isAiEnabled(resume.getIsAiEnabled())
                // 设置创建时间
                .createdAt(resume.getCreatedAt())
                // 设置更新时间
                .updatedAt(resume.getUpdatedAt())
                // 完成构建
                .build();
    }

    // 从上传文件中提取文本内容方法
    // 支持多种文件格式：TXT 直接读取、PDF/DOCX 等通过 Apache Tika 解析
    // 提取的文本用于后续的 AI 简历解析流程
    // @param file 上传的文件对象（MultipartFile）
    // @return String 提取出的文本内容
    // @throws BusinessException 如果文件为空、内容为空或解析失败
    public String extractTextFromFile(MultipartFile file) {
        // 检查文件是否为 null 或空文件，如果是则抛出业务异常
        if (file == null || file.isEmpty()) {
            // 文件为空，抛出业务异常
            throw new BusinessException("文件不能为空");
        }

        // 获取文件的原始文件名
        String originalFilename = file.getOriginalFilename();
        // 初始化文件扩展名为空字符串
        String extension = "";
        // 如果原始文件名不为 null 且包含点号（有扩展名）
        if (originalFilename != null && originalFilename.contains(".")) {
            // 提取最后一个点号之后的部分作为扩展名，并转为小写
            extension = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        }

        // 使用 try-with-resources 自动关闭输入流
        try (InputStream inputStream = file.getInputStream()) {
            // 如果是 TXT 纯文本文件，直接按 UTF-8 编码读取全部字节为字符串
            if ("txt".equals(extension)) {
                // 将文件字节按 UTF-8 解码为字符串并返回
                return new String(file.getBytes(), StandardCharsets.UTF_8);
            }

            // 对于非 TXT 文件（如 PDF、DOCX），使用 Apache Tika 进行文本提取
            // Tika 是一个内容分析工具包，支持从多种文档格式中提取文本和元数据
            Tika tika = new Tika();
            // 设置最大提取字符串长度为 500,000 字符，防止超大文件导致内存溢出
            tika.setMaxStringLength(500_000);
            // 使用 Tika 解析输入流并提取文本内容
            String text = tika.parseToString(inputStream);

            // 检查提取的文本是否为 null 或空白，如果是则说明文件内容无法提取
            if (text == null || text.isBlank()) {
                // 提取结果为空，抛出业务异常，提示用户确认文件内容
                throw new BusinessException("无法从文件中提取文本内容，请确认文件内容非空");
            }

            // 记录文件文本提取成功的日志，包含文件名、扩展名和提取文本的长度
            log.info("Extracted text from file: name={}, ext={}, length={}", originalFilename, extension, text.length());
            // 返回提取的文本内容
            return text;
        } catch (BusinessException e) {
            // 业务异常直接向上抛出，不包装为其他异常
            throw e;
        } catch (Exception e) {
            // 捕获 Tika 解析或其他 IO 异常，记录错误日志
            log.error("Failed to extract text from file: {}", e.getMessage());
            // 抛出业务异常，提示用户文件格式可能不正确
            throw new BusinessException("文件解析失败，请确认文件格式正确（支持 PDF、DOCX、TXT）");
        }
    }
}
