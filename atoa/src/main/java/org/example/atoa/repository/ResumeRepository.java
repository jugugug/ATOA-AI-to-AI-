// 简历数据访问层：提供对resume表的CRUD操作和自定义查询方法
// Spring Data JPA会根据方法名自动生成SQL实现（Derived Query Method）
package org.example.atoa.repository;

// 简历实体类
import org.example.atoa.model.entity.Resume;
// Spring Data JPA基础仓库接口，提供save/findById/findAll等标准CRUD方法
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// 继承JpaRepository<Resume, Long>：
//   第一个泛型参数Resume：实体类型
//   第二个泛型参数Long：主键类型
// Spring会自动为该接口生成实现类（代理对象），无需手写SQL
public interface ResumeRepository extends JpaRepository<Resume, Long> {

    // 根据用户ID查询该用户的简历
    // 返回Optional因为一个用户可能还没有创建简历
    // Spring Data JPA会自动生成：SELECT * FROM resume WHERE user_id = ?
    Optional<Resume> findByUserId(Long userId);

    // 判断某个用户是否已创建简历
    // Spring Data JPA会自动生成：SELECT COUNT(*) > 0 FROM resume WHERE user_id = ?
    boolean existsByUserId(Long userId);

    // 根据AI匹配开关状态查询简历列表
    // 用于定时匹配任务中获取所有开启AI匹配的简历
    // Spring Data JPA会自动生成：SELECT * FROM resume WHERE is_ai_enabled = ?
    List<Resume> findByIsAiEnabled(Boolean isAiEnabled);
}
