// 岗位数据访问层：提供对job_posting表的CRUD操作和自定义查询方法
// Spring Data JPA会根据方法名自动生成SQL实现（Derived Query Method）
package org.example.atoa.repository;

// 岗位实体类
import org.example.atoa.model.entity.JobPosting;
// 岗位状态枚举（OPEN/CLOSED等）
import org.example.atoa.model.enums.JobStatus;
// Spring Data JPA基础仓库接口，提供save/findById/findAll等标准CRUD方法
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 继承JpaRepository<JobPosting, Long>：
//   第一个泛型参数JobPosting：实体类型
//   第二个泛型参数Long：主键类型
// Spring会自动为该接口生成实现类（代理对象），无需手写SQL
public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    // 根据用户ID查询该用户发布的所有岗位
    // Spring Data JPA会自动生成：SELECT * FROM job_posting WHERE user_id = ?
    List<JobPosting> findByUserId(Long userId);

    // 根据岗位状态查询岗位列表
    // Spring Data JPA会自动生成：SELECT * FROM job_posting WHERE status = ?
    List<JobPosting> findByStatus(JobStatus status);

    // 根据用户ID和岗位状态查询该用户的特定状态岗位
    // Spring Data JPA会自动生成：SELECT * FROM job_posting WHERE user_id = ? AND status = ?
    List<JobPosting> findByUserIdAndStatus(Long userId, JobStatus status);

    // 统计某个用户发布的岗位数量
    // Spring Data JPA会自动生成：SELECT COUNT(*) FROM job_posting WHERE user_id = ?
    long countByUserId(Long userId);

    // 根据AI匹配开关和岗位状态查询岗位列表
    // 用于定时匹配任务中获取所有开启AI匹配且状态为OPEN的岗位
    // Spring Data JPA会自动生成：SELECT * FROM job_posting WHERE is_ai_enabled = ? AND status = ?
    List<JobPosting> findByIsAiEnabledAndStatus(Boolean isAiEnabled, JobStatus status);
}
