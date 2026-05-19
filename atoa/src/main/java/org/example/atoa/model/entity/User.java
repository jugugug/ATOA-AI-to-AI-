// 用户实体类：映射数据库 user 表，实现 Spring Security 的 UserDetails 接口以支持认证授权
package org.example.atoa.model.entity;

// 导入 JPA 实体相关注解
import jakarta.persistence.*;
// 导入 Lombok 注解，自动生成全参构造函数
import lombok.AllArgsConstructor;
// 导入 Lombok 建造者模式注解
import lombok.Builder;
// 导入 Lombok Data 注解，自动生成 getter/setter/toString/equals/hashCode
import lombok.Data;
// 导入 Lombok 无参构造函数注解
import lombok.NoArgsConstructor;
// 导入用户角色枚举
import org.example.atoa.model.enums.UserRole;
// 导入 Hibernate 创建时间戳注解
import org.hibernate.annotations.CreationTimestamp;
// 导入 Hibernate 更新时间戳注解
import org.hibernate.annotations.UpdateTimestamp;
// 导入 Spring Security 的授权信息接口
import org.springframework.security.core.GrantedAuthority;
// 导入 Spring Security 的简单授权实现类
import org.springframework.security.core.authority.SimpleGrantedAuthority;
// 导入 Spring Security 的用户详情接口
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
// 导入集合接口
import java.util.Collection;
// 导入 List 集合类
import java.util.List;

// 自动生成 getter/setter 等方法
@Data
// 标记为 JPA 实体类，映射到数据库表
@Entity
// 启用建造者模式创建对象
@Builder
// 自动生成无参构造函数
@NoArgsConstructor
// 自动生成全参构造函数
@AllArgsConstructor
// 指定映射的数据库表名为 "user"
@Table(name = "user")
// 实现 UserDetails 接口，使该类可作为 Spring Security 的认证主体
public class User implements UserDetails {

    // 主键字段，自增策略
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 用户名字段，不允许为空，唯一约束，最大长度 50
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    // 密码字段，不允许为空（存储 BCrypt 加密后的密文）
    @Column(nullable = false)
    private String password;

    // 邮箱字段，唯一约束，最大长度 100
    @Column(unique = true, length = 100)
    private String email;

    // 手机号字段，最大长度 20
    @Column(length = 20)
    private String phone;

    // 用户角色枚举，以字符串形式存储到数据库，不允许为空
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    // 头像 URL 字段，最大长度 500
    @Column(length = 500)
    private String avatar;

    // 账号状态字段，默认值为 1（正常），0 表示禁用
    @Builder.Default
    @Column(nullable = false)
    private Integer status = 1;

    // 创建时间，由 Hibernate 自动填充，不可更新
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // 更新时间，由 Hibernate 自动填充
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // 实现 UserDetails 接口：返回用户的权限集合，根据角色生成 ROLE_ 前缀的权限
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // 将用户角色转换为 Spring Security 的 SimpleGrantedAuthority
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    // 实现 UserDetails 接口：判断账号是否未过期，状态为 1 时未过期
    @Override
    public boolean isAccountNonExpired() {
        return status == 1;
    }

    // 实现 UserDetails 接口：判断账号是否未锁定，状态为 1 时未锁定
    @Override
    public boolean isAccountNonLocked() {
        return status == 1;
    }

    // 实现 UserDetails 接口：判断凭证是否未过期，始终返回 true
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    // 实现 UserDetails 接口：判断账号是否启用，状态为 1 时启用
    @Override
    public boolean isEnabled() {
        return status == 1;
    }
}
