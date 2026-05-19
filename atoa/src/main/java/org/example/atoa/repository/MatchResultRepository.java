// 匹配结果数据访问层：提供对match_result表的CRUD操作和自定义查询方法
// Spring Data JPA会根据方法名自动生成SQL实现（Derived Query Method）
package org.example.atoa.repository;

// 匹配结果实体类
import org.example.atoa.model.entity.MatchResult;
// 匹配状态枚举
import org.example.atoa.model.enums.MatchStatus;
// Spring Data JPA基础仓库接口，提供save/findById/findAll等标准CRUD方法
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 继承JpaRepository<MatchResult, Long>：
//   第一个泛型参数MatchResult：实体类型
//   第二个泛型参数Long：主键类型
// Spring会自动为该接口生成实现类（代理对象），无需手写SQL
public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

    // 根据简历ID查询该简历的所有匹配结果
    // Spring Data JPA会自动生成：SELECT * FROM match_result WHERE resume_id = ?
    List<MatchResult> findByResumeId(Long resumeId);

    // 根据岗位ID查询该岗位的所有匹配结果
    // Spring Data JPA会自动生成：SELECT * FROM match_result WHERE job_id = ?
    List<MatchResult> findByJobId(Long jobId);

    // 根据简历ID和匹配状态查询匹配结果
    // Spring Data JPA会自动生成：SELECT * FROM match_result WHERE resume_id = ? AND status = ?
    List<MatchResult> findByResumeIdAndStatus(Long resumeId, MatchStatus status);

    // 根据岗位ID和匹配状态查询匹配结果
    // Spring Data JPA会自动生成：SELECT * FROM match_result WHERE job_id = ? AND status = ?
    List<MatchResult> findByJobIdAndStatus(Long jobId, MatchStatus status);

    // 判断某对简历-岗位是否已存在匹配记录（用于去重检查）
    // Spring Data JPA会自动生成：SELECT COUNT(*) > 0 FROM match_result WHERE resume_id = ? AND job_id = ?
    // 返回true表示已存在，避免重复匹配
    boolean existsByResumeIdAndJobId(Long resumeId, Long jobId);
}
