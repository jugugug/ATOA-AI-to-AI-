// 数据库连接检查器：在应用启动时检测数据库连接，支持重试机制和定时健康巡检，实现优雅降级
package org.example.atoa.config;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入 Spring Boot 应用就绪事件，在应用完全启动后触发
import org.springframework.boot.context.event.ApplicationReadyEvent;
// 导入 Spring 的事件监听注解
import org.springframework.context.event.EventListener;
// 导入 Spring 的组件注解
import org.springframework.stereotype.Component;

// 导入 JDBC 数据源接口
import javax.sql.DataSource;
// 导入 JDBC 连接接口
import java.sql.Connection;
// 导入 SQL 异常类
import java.sql.SQLException;
// 导入线程池工厂类，用于创建定时任务执行器
import java.util.concurrent.Executors;
// 导入定时任务执行器接口
import java.util.concurrent.ScheduledExecutorService;
// 导入时间单位枚举
import java.util.concurrent.TimeUnit;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 注册为 Spring 组件，由容器管理
@Component
// 自动生成包含 dataSource 字段的构造函数，实现依赖注入
@RequiredArgsConstructor
public class DatabaseConnectionChecker {

    // 注入数据源实例，用于获取数据库连接
    private final DataSource dataSource;

    // 最大重试次数，启动时最多尝试 5 次连接数据库
    private static final int MAX_RETRIES = 5;
    // 重试间隔时间（秒），每次重试之间等待 10 秒
    private static final long RETRY_INTERVAL_SECONDS = 10;
    // 定期检查间隔时间（秒），每 60 秒进行一次数据库健康检查
    private static final long PERIODIC_CHECK_SECONDS = 60;

    // 使用 volatile 修饰保证多线程可见性，标记数据库当前是否可用
    private volatile boolean databaseAvailable = false;
    // 创建单线程定时任务执行器，用于定期执行数据库健康检查
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        // 创建守护线程，确保应用关闭时该线程不会阻止 JVM 退出
        Thread t = new Thread(r, "db-health-checker");
        // 设置为守护线程
        t.setDaemon(true);
        // 返回创建的线程
        return t;
    });

    // 监听应用就绪事件，在 Spring Boot 完全启动后执行数据库连接检查
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        // 输出日志，标记开始数据库连接检查
        log.info("Starting database connection check...");
        // 执行带重试的连接检查
        checkWithRetry();
        // 调度定时健康检查任务，初始延迟和间隔均为 60 秒
        scheduler.scheduleAtFixedRate(this::periodicCheck, PERIODIC_CHECK_SECONDS, PERIODIC_CHECK_SECONDS, TimeUnit.SECONDS);
    }

    // 带重试的数据库连接检查方法
    private void checkWithRetry() {
        // 循环尝试连接，最多 MAX_RETRIES 次
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            // 输出当前尝试次数
            log.info("Database connection attempt {}/{}", attempt, MAX_RETRIES);
            // 尝试测试连接
            if (testConnection()) {
                // 连接成功，标记数据库可用
                databaseAvailable = true;
                // 输出成功日志
                log.info("Database connection established successfully");
                // 连接成功，直接返回
                return;
            }
            // 连接失败且还有剩余重试次数
            if (attempt < MAX_RETRIES) {
                try {
                    // 输出警告日志，提示即将重试
                    log.warn("Database connection failed, retrying in {} seconds...", RETRY_INTERVAL_SECONDS);
                    // 等待指定的重试间隔时间
                    Thread.sleep(RETRY_INTERVAL_SECONDS * 1000);
                } catch (InterruptedException e) {
                    // 线程被中断时恢复中断标志并退出循环
                    Thread.currentThread().interrupt();
                    // 跳出重试循环
                    break;
                }
            }
        }
        // 所有重试均失败，标记数据库不可用
        databaseAvailable = false;
        // 输出错误日志，提示应用运行在降级模式
        log.error("Database connection failed after {} retries. Application running in degraded mode.", MAX_RETRIES);
    }

    // 定期健康检查方法，由定时任务调度器调用
    private void periodicCheck() {
        // 保存之前的可用状态，用于检测状态变化
        boolean wasAvailable = databaseAvailable;
        // 执行连接测试并更新当前状态
        databaseAvailable = testConnection();
        // 检测从不可用恢复为可用的状态变化
        if (!wasAvailable && databaseAvailable) {
            // 数据库连接恢复，输出信息日志
            log.info("Database connection restored!");
        // 检测从可用变为不可用的状态变化
        } else if (wasAvailable && !databaseAvailable) {
            // 数据库连接丢失，输出警告日志
            log.warn("Database connection lost! Switching to degraded mode.");
        }
    }

    // 实际执行数据库连接测试的方法
    private boolean testConnection() {
        // 使用 try-with-resources 自动关闭连接
        try (Connection conn = dataSource.getConnection()) {
            // 验证连接在 5 秒内是否有效
            return conn.isValid(5);
        } catch (SQLException e) {
            // 连接测试失败，输出调试级别日志（避免定时检查刷屏）
            log.debug("Database connection test failed: {}", e.getMessage());
            // 返回 false 表示连接不可用
            return false;
        }
    }

    // 公开方法：供其他组件查询数据库当前是否可用
    public boolean isDatabaseAvailable() {
        // 返回 volatile 修饰的数据库可用状态
        return databaseAvailable;
    }
}
