// 职位服务：处理职位的创建、更新、删除、查询等业务逻辑
// 该服务是职位管理的核心业务层，负责职位的完整生命周期管理
// 包括创建职位（仅招聘方）、查询职位、更新职位、删除职位、切换AI匹配开关等操作
package org.example.atoa.service;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入自定义业务异常类，用于抛出业务逻辑相关的异常
import org.example.atoa.common.BusinessException;
// 导入职位创建请求 DTO
import org.example.atoa.model.dto.request.JobPostingCreateRequest;
// 导入职位更新请求 DTO
import org.example.atoa.model.dto.request.JobPostingUpdateRequest;
// 导入职位响应 DTO
import org.example.atoa.model.dto.response.JobPostingResponse;
// 导入职位实体类，映射数据库中的职位表
import org.example.atoa.model.entity.JobPosting;
// 导入用户实体类，用于验证操作权限
import org.example.atoa.model.entity.User;
// 导入职位状态枚举，定义 OPEN（开放）和 CLOSED（关闭）两种状态
import org.example.atoa.model.enums.JobStatus;
// 导入用户角色枚举，用于验证操作权限
import org.example.atoa.model.enums.UserRole;
// 导入职位数据访问接口，提供职位表的数据库操作
import org.example.atoa.repository.JobPostingRepository;
// 导入用户数据访问接口，提供用户表的数据库操作
import org.example.atoa.repository.UserRepository;
// 导入 Spring 的 Service 注解，标记该类为业务服务组件
import org.springframework.stereotype.Service;
// 导入 Spring 的事务注解，标记方法需要在事务中执行
import org.springframework.transaction.annotation.Transactional;

// 导入 List 集合类，用于返回职位列表
import java.util.List;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
// 职位服务类：处理职位的创建、查询、更新、删除和AI开关等业务逻辑
public class JobPostingService {

    // 职位数据访问接口，通过构造函数注入，提供职位表的数据库操作
    private final JobPostingRepository jobPostingRepository;
    // 用户数据访问接口，通过构造函数注入，用于验证操作权限和查询用户信息
    private final UserRepository userRepository;

    // 创建职位方法
    // 验证用户角色为招聘方，创建新职位并保存到数据库
    // @param userId 用户ID，必须是招聘方角色
    // @param request 职位创建请求，包含职位的各项信息
    // @return JobPostingResponse 职位响应 DTO
    // @throws BusinessException 如果用户不存在、不是招聘方角色
    @Transactional
    public JobPostingResponse createJobPosting(Long userId, JobPostingCreateRequest request) {
        // 根据用户ID查询用户，如果不存在则抛出业务异常
        User user = userRepository.findById(userId)
                // 用户不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 验证用户角色是否为招聘方，如果不是则抛出业务异常
        if (user.getRole() != UserRole.RECRUITER) {
            // 非招聘方角色，抛出业务异常
            throw new BusinessException("仅招聘方可以发布职位");
        }

        // 使用 Builder 模式构建职位实体对象
        JobPosting job = JobPosting.builder()
                // 设置职位所属用户（招聘方）
                .user(user)
                // 设置职位标题
                .title(request.getTitle())
                // 设置公司名称
                .companyName(request.getCompanyName())
                // 设置公司规模
                .companySize(request.getCompanySize())
                // 设置工作地点
                .location(request.getLocation())
                // 设置薪资范围
                .salaryRange(request.getSalaryRange())
                // 设置学历要求
                .educationRequired(request.getEducationRequired())
                // 设置经验要求
                .experienceRequired(request.getExperienceRequired())
                // 设置技能要求
                .skillsRequired(request.getSkillsRequired())
                // 设置职位描述
                .jobDescription(request.getJobDescription())
                // 设置加分项
                .bonusPoints(request.getBonusPoints())
                // 设置AI匹配开关，如果请求中未指定则默认为 false
                .isAiEnabled(request.getIsAiEnabled() != null ? request.getIsAiEnabled() : false)
                // 完成构建
                .build();

        // 将职位实体保存到数据库，返回包含自增ID的持久化对象
        job = jobPostingRepository.save(job);
        // 记录职位创建成功的日志，包含职位ID和用户ID
        log.info("JobPosting created: id={}, userId={}", job.getId(), userId);

        // 调用转换方法将职位实体转换为响应 DTO 并返回
        return toResponse(job);
    }

    // 根据职位ID查询职位方法
    // @param jobPostingId 职位ID
    // @return JobPostingResponse 职位响应 DTO
    // @throws BusinessException 如果职位不存在
    public JobPostingResponse getJobPostingById(Long jobPostingId) {
        // 根据职位ID查询职位，如果不存在则抛出业务异常
        JobPosting job = jobPostingRepository.findById(jobPostingId)
                // 职位不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("职位不存在"));
        // 调用转换方法将职位实体转换为响应 DTO 并返回
        return toResponse(job);
    }

    // 查询当前用户发布的所有职位方法
    // @param userId 用户ID
    // @return List<JobPostingResponse> 职位响应 DTO 列表
    public List<JobPostingResponse> getMyJobPostings(Long userId) {
        // 根据用户ID查询所有职位，将每个职位实体转换为响应 DTO，收集为列表返回
        return jobPostingRepository.findByUserId(userId).stream()
                // 对每个职位实体调用 toResponse 方法进行转换
                .map(this::toResponse)
                // 将流收集为不可变列表
                .toList();
    }

    // 查询所有开放状态的职位方法
    // @return List<JobPostingResponse> 所有状态为 OPEN 的职位响应 DTO 列表
    public List<JobPostingResponse> getOpenJobPostings() {
        // 根据状态查询所有开放职位，将每个职位实体转换为响应 DTO，收集为列表返回
        return jobPostingRepository.findByStatus(JobStatus.OPEN).stream()
                // 对每个职位实体调用 toResponse 方法进行转换
                .map(this::toResponse)
                // 将流收集为不可变列表
                .toList();
    }

    // 更新职位信息方法
    // 验证操作权限（只能更新自己发布的职位），支持部分更新（null字段不更新）
    // @param userId 用户ID，用于验证操作权限
    // @param jobPostingId 职位ID
    // @param request 职位更新请求，包含要更新的字段
    // @return JobPostingResponse 更新后的职位响应 DTO
    // @throws BusinessException 如果职位不存在或无权修改
    @Transactional
    public JobPostingResponse updateJobPosting(Long userId, Long jobPostingId, JobPostingUpdateRequest request) {
        // 根据职位ID查询职位，如果不存在则抛出业务异常
        JobPosting job = jobPostingRepository.findById(jobPostingId)
                // 职位不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("职位不存在"));

        // 验证当前用户是否为职位的发布者，如果不是则抛出权限异常
        if (!job.getUser().getId().equals(userId)) {
            // 非职位发布者，抛出业务异常
            throw new BusinessException("无权修改此职位");
        }

        // 以下为部分更新逻辑：仅更新请求中非 null 的字段
        // 如果请求中包含标题更新
        if (request.getTitle() != null) job.setTitle(request.getTitle());
        // 如果请求中包含公司名称更新
        if (request.getCompanyName() != null) job.setCompanyName(request.getCompanyName());
        // 如果请求中包含公司规模更新
        if (request.getCompanySize() != null) job.setCompanySize(request.getCompanySize());
        // 如果请求中包含工作地点更新
        if (request.getLocation() != null) job.setLocation(request.getLocation());
        // 如果请求中包含薪资范围更新
        if (request.getSalaryRange() != null) job.setSalaryRange(request.getSalaryRange());
        // 如果请求中包含学历要求更新
        if (request.getEducationRequired() != null) job.setEducationRequired(request.getEducationRequired());
        // 如果请求中包含经验要求更新
        if (request.getExperienceRequired() != null) job.setExperienceRequired(request.getExperienceRequired());
        // 如果请求中包含技能要求更新
        if (request.getSkillsRequired() != null) job.setSkillsRequired(request.getSkillsRequired());
        // 如果请求中包含职位描述更新
        if (request.getJobDescription() != null) job.setJobDescription(request.getJobDescription());
        // 如果请求中包含加分项更新
        if (request.getBonusPoints() != null) job.setBonusPoints(request.getBonusPoints());
        // 如果请求中包含AI开关更新
        if (request.getIsAiEnabled() != null) job.setIsAiEnabled(request.getIsAiEnabled());

        // 如果请求中包含状态更新
        if (request.getStatus() != null) {
            try {
                // 将字符串状态转换为 JobStatus 枚举值
                job.setStatus(JobStatus.valueOf(request.getStatus()));
            } catch (IllegalArgumentException e) {
                // 状态值无效，抛出业务异常
                throw new BusinessException("无效的职位状态: " + request.getStatus());
            }
        }

        // 将更新后的职位实体保存到数据库
        job = jobPostingRepository.save(job);
        // 记录职位更新成功的日志
        log.info("JobPosting updated: id={}", job.getId());

        // 调用转换方法将更新后的职位实体转换为响应 DTO 并返回
        return toResponse(job);
    }

    // 删除职位方法
    // 验证操作权限（只能删除自己发布的职位），从数据库中删除职位记录
    // @param userId 用户ID，用于验证操作权限
    // @param jobPostingId 职位ID
    // @throws BusinessException 如果职位不存在或无权删除
    @Transactional
    public void deleteJobPosting(Long userId, Long jobPostingId) {
        // 根据职位ID查询职位，如果不存在则抛出业务异常
        JobPosting job = jobPostingRepository.findById(jobPostingId)
                // 职位不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("职位不存在"));

        // 验证当前用户是否为职位的发布者，如果不是则抛出权限异常
        if (!job.getUser().getId().equals(userId)) {
            // 非职位发布者，抛出业务异常
            throw new BusinessException("无权删除此职位");
        }

        // 从数据库中删除职位记录
        jobPostingRepository.delete(job);
        // 记录职位删除成功的日志
        log.info("JobPosting deleted: id={}", jobPostingId);
    }

    // 切换职位AI匹配开关方法
    // 验证操作权限（只能操作自己发布的职位），更新职位的AI匹配开关状态
    // @param userId 用户ID，用于验证操作权限
    // @param jobPostingId 职位ID
    // @param enabled AI开关状态，true为开启，false为关闭
    // @throws BusinessException 如果职位不存在或无权操作
    @Transactional
    public void toggleAiEnabled(Long userId, Long jobPostingId, Boolean enabled) {
        // 根据职位ID查询职位，如果不存在则抛出业务异常
        JobPosting job = jobPostingRepository.findById(jobPostingId)
                // 职位不存在时抛出业务异常
                .orElseThrow(() -> new BusinessException("职位不存在"));

        // 验证当前用户是否为职位的发布者，如果不是则抛出权限异常
        if (!job.getUser().getId().equals(userId)) {
            // 非职位发布者，抛出业务异常
            throw new BusinessException("无权操作此职位");
        }

        // 更新职位的AI匹配开关状态
        job.setIsAiEnabled(enabled);
        // 将更新后的职位实体保存到数据库
        jobPostingRepository.save(job);
        // 记录AI开关切换成功的日志
        log.info("JobPosting AI status toggled: id={}, enabled={}", jobPostingId, enabled);
    }

    // 将职位实体转换为响应 DTO 的私有方法
    // 提取职位的关键信息，构建用于返回给前端的职位响应对象
    // @param job 职位实体对象
    // @return JobPostingResponse 职位响应 DTO
    private JobPostingResponse toResponse(JobPosting job) {
        // 使用 Builder 模式构建职位响应 DTO
        return JobPostingResponse.builder()
                // 设置职位ID
                .id(job.getId())
                // 设置职位所属用户ID
                .userId(job.getUser().getId())
                // 设置职位标题
                .title(job.getTitle())
                // 设置公司名称
                .companyName(job.getCompanyName())
                // 设置公司规模
                .companySize(job.getCompanySize())
                // 设置工作地点
                .location(job.getLocation())
                // 设置薪资范围
                .salaryRange(job.getSalaryRange())
                // 设置学历要求
                .educationRequired(job.getEducationRequired())
                // 设置经验要求
                .experienceRequired(job.getExperienceRequired())
                // 设置技能要求
                .skillsRequired(job.getSkillsRequired())
                // 设置职位描述
                .jobDescription(job.getJobDescription())
                // 设置加分项
                .bonusPoints(job.getBonusPoints())
                // 设置职位状态（枚举转字符串）
                .status(job.getStatus().name())
                // 设置AI匹配开关状态
                .isAiEnabled(job.getIsAiEnabled())
                // 设置创建时间
                .createdAt(job.getCreatedAt())
                // 设置更新时间
                .updatedAt(job.getUpdatedAt())
                // 完成构建
                .build();
    }
}
