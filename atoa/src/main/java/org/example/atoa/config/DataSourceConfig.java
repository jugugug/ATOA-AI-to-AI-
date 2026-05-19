// 数据源配置类：配置 HikariCP 连接池参数，支持数据库连接重试和优雅降级
package org.example.atoa.config;

// 导入 HikariCP 数据源实现类
import com.zaxxer.hikari.HikariDataSource;
// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;
// 导入 Spring Boot 自动配置的数据源属性类，用于读取 application.yml 中的数据源配置
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
// 导入 Spring 的配置属性绑定注解，将 yml 中的 hikari 配置映射到数据源
import org.springframework.boot.context.properties.ConfigurationProperties;
// 导入 Spring 的 Bean 定义注解
import org.springframework.context.annotation.Bean;
// 导入 Spring 的配置类注解
import org.springframework.context.annotation.Configuration;

// 导入 JDBC 数据源接口
import javax.sql.DataSource;
// 导入 JDBC 连接接口
import java.sql.Connection;
// 导入 SQL 异常类
import java.sql.SQLException;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 标记该类为 Spring 配置类
@Configuration
public class DataSourceConfig {

    // 定义数据源 Bean，Spring 容器管理其生命周期
    @Bean
    // 将 application.yml 中 spring.datasource.hikari 下的属性绑定到 HikariDataSource
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties properties) {
        // 使用 Spring Boot 提供的属性类初始化数据源构建器，指定类型为 HikariDataSource
        HikariDataSource dataSource = properties
                .initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();

        // 设置连接超时时间为 10 秒，超过此时间未获取到连接将抛出异常
        dataSource.setConnectionTimeout(10000);
        // 设置连接测试查询语句，用于验证连接是否有效
        dataSource.setConnectionTestQuery("SELECT 1");
        // 设置连接池最大连接数为 20，控制数据库并发连接上限
        dataSource.setMaximumPoolSize(20);
        // 设置连接池最小空闲连接数为 5，保证基本连接可用性
        dataSource.setMinimumIdle(5);
        // 设置空闲连接超时时间为 5 分钟（300000毫秒），超时后空闲连接将被回收
        dataSource.setIdleTimeout(300000);
        // 设置连接最大生命周期为 30 分钟（1800000毫秒），防止长时间使用同一连接导致的问题
        dataSource.setMaxLifetime(1800000);
        // 设置连接获取超时时间为 30 秒（30000毫秒），等待可用连接的最长时间
        dataSource.setConnectionTimeout(30000);
        // 设置初始化失败超时为 -1，表示数据库不可用时不阻止应用启动，实现优雅降级
        dataSource.setInitializationFailTimeout(-1);

        // 输出日志，标记数据源已配置为支持重试的初始化模式
        log.info("DataSource configured with retry-enabled initialization");
        // 返回配置完成的数据源实例
        return dataSource;
    }

    // 静态工具方法：测试数据源连接是否可用
    public static boolean testConnection(DataSource dataSource) {
        // 使用 try-with-resources 自动关闭连接
        try (Connection conn = dataSource.getConnection()) {
            // 使用 JDBC 标准方法验证连接在 5 秒内是否有效
            return conn.isValid(5);
        } catch (SQLException e) {
            // 连接测试失败时记录错误日志
            log.error("Database connection test failed: {}", e.getMessage());
            // 返回 false 表示连接不可用
            return false;
        }
    }
}
