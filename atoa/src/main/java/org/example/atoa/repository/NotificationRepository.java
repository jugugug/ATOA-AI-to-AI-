// 通知数据仓库接口：提供通知实体的数据库查询方法，包括按用户查询、未读计数和批量已读标记
package org.example.atoa.repository;

// 导入通知实体类，映射数据库中的 notification 表
import org.example.atoa.model.entity.Notification;
// 导入 Spring Data 的分页结果接口，用于返回分页查询结果
import org.springframework.data.domain.Page;
// 导入 Spring Data 的分页请求接口，用于构建分页参数（页码、每页大小、排序等）
import org.springframework.data.domain.Pageable;
// 导入 Spring Data JPA 的基础仓库接口，自动提供 CRUD 操作
import org.springframework.data.jpa.repository.JpaRepository;
// 导入修改查询注解，标记执行更新/删除操作的 JPQL 查询方法
import org.springframework.data.jpa.repository.Modifying;
// 导入查询注解，用于定义自定义的 JPQL 查询语句
import org.springframework.data.jpa.repository.Query;
// 导入命名参数注解，用于将方法参数绑定到 JPQL 查询中的命名参数
import org.springframework.data.repository.query.Param;

// 导入 List 集合类，用于返回通知列表
import java.util.List;

// 通知数据仓库接口，继承 JpaRepository 自动获得基础的 CRUD 操作，主键类型为 Long
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // 根据用户ID查询所有通知，按创建时间降序排列（最新通知在前）
    // Spring Data JPA 根据方法名自动生成 SQL：SELECT * FROM notification WHERE user_id = ? ORDER BY created_at DESC
    // userId 用户ID，用于筛选指定用户的通知
    // 返回该用户的所有通知列表，按时间倒序
    List<Notification> findByUser_IdOrderByCreatedAtDesc(Long userId);

    // 根据用户ID分页查询通知，按创建时间降序排列（最新通知在前）
    // Spring Data JPA 根据方法名自动生成分页 SQL
    // userId 用户ID，用于筛选指定用户的通知
    // pageable 分页参数，包含页码、每页大小和排序信息
    // 返回分页的通知结果，包含当前页数据和总记录数等分页元信息
    Page<Notification> findByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    // 统计指定用户的未读通知数量，用于前端显示未读角标
    // Spring Data JPA 根据方法名自动生成 SQL：SELECT COUNT(*) FROM notification WHERE user_id = ? AND is_read = false
    // userId 用户ID
    // 返回该用户的未读通知数量
    long countByUser_IdAndIsReadFalse(Long userId);

    // 批量将指定用户的所有未读通知标记为已读
    // 使用自定义 JPQL 更新语句，一次性更新所有符合条件的记录，避免逐条更新带来的性能问题
    // @Modifying 注解标记这是一个修改操作（非查询），需要配合 @Transactional 使用
    // @Query 注解定义 JPQL 更新语句：将指定用户ID下所有未读通知的 is_read 字段设为 true
    // userId 用户ID，通过 @Param 绑定到 JPQL 中的 :userId 占位符
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.id = :userId AND n.isRead = false")
    void markAllAsReadByUserId(@Param("userId") Long userId);
}
