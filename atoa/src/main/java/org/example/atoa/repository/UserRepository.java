// 用户数据仓库接口：提供用户实体的数据库查询方法，包括按用户名、邮箱查找和存在性检查
package org.example.atoa.repository;

// 导入用户实体类
import org.example.atoa.model.entity.User;
// 导入用户角色枚举，用于按角色统计用户数量
import org.example.atoa.model.enums.UserRole;
// 导入 Spring Data JPA 的基础仓库接口，提供 CRUD 和分页等通用操作
import org.springframework.data.jpa.repository.JpaRepository;

// 导入 Optional 容器类，用于安全地包装可能为 null 的查询结果
import java.util.Optional;

// 用户数据仓库接口，继承 JpaRepository 自动获得基础的 CRUD 操作，主键类型为 Long
public interface UserRepository extends JpaRepository<User, Long> {

    // 根据用户名查找用户，返回 Optional 包装的用户对象（用户名唯一）
    Optional<User> findByUsername(String username);

    // 根据邮箱查找用户，返回 Optional 包装的用户对象（邮箱唯一）
    Optional<User> findByEmail(String email);

    // 检查指定用户名是否已存在，用于注册时的唯一性校验
    boolean existsByUsername(String username);

    // 检查指定邮箱是否已存在，用于注册和更新时的唯一性校验
    boolean existsByEmail(String email);

    // 统计指定角色的用户数量，用于数据分析和仪表盘展示
    long countByRole(UserRole role);
}
