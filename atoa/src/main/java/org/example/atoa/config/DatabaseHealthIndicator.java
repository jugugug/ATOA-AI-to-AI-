// 数据库健康指示器：提供数据库连接状态检查能力，供系统状态端点调用
package org.example.atoa.config;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入 Spring 的组件注解
import org.springframework.stereotype.Component;

// 导入 JDBC 数据源接口
import javax.sql.DataSource;
// 导入 JDBC 连接接口
import java.sql.Connection;
// 导入 SQL 异常类
import java.sql.SQLException;
// 导入 HashMap 用于存储健康检查结果
import java.util.HashMap;
// 导入 Map 接口
import java.util.Map;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 注册为 Spring 组件
@Component
// 自动生成包含 dataSource 字段的构造函数
@RequiredArgsConstructor
public class DatabaseHealthIndicator {

    // 注入数据源实例，用于获取数据库连接进行健康检查
    private final DataSource dataSource;

    // 执行数据库健康检查，返回包含状态信息的 Map
    public Map<String, Object> check() {
        // 创建结果 Map，用于存储健康检查的各项指标
        Map<String, Object> result = new HashMap<>();
        // 使用 try-with-resources 自动关闭连接
        try (Connection conn = dataSource.getConnection()) {
            // 验证连接在 5 秒内是否有效
            if (conn.isValid(5)) {
                // 连接有效，设置状态为 UP（健康）
                result.put("status", "UP");
                // 标记数据库类型为 MySQL
                result.put("database", "MySQL");
                // 标记连接状态为已连接
                result.put("connected", true);
            } else {
                // 连接无效，设置状态为 DOWN（故障）
                result.put("status", "DOWN");
                // 标记数据库类型为 MySQL
                result.put("database", "MySQL");
                // 标记连接状态为未连接
                result.put("connected", false);
            }
        } catch (SQLException e) {
            // 捕获 SQL 异常，记录错误日志
            log.error("Database health check failed: {}", e.getMessage());
            // 设置状态为 DOWN（故障）
            result.put("status", "DOWN");
            // 标记数据库类型为 MySQL
            result.put("database", "MySQL");
            // 标记连接状态为未连接
            result.put("connected", false);
            // 将异常信息添加到结果中，便于排查问题
            result.put("error", e.getMessage());
        }
        // 返回健康检查结果
        return result;
    }
}
