// 异步任务配置类：配置 AI 匹配等耗时任务的线程池，避免阻塞主请求线程
package org.example.atoa.config;

// 导入 Spring 的 Bean 定义注解
import org.springframework.context.annotation.Bean;
// 导入 Spring 的配置类注解
import org.springframework.context.annotation.Configuration;
// 导入 Spring 的异步任务启用注解
import org.springframework.scheduling.annotation.EnableAsync;
// 导入 Spring 的线程池任务执行器实现类
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

// 导入 Java 的 Executor 接口
import java.util.concurrent.Executor;

// 标记该类为 Spring 配置类
@Configuration
// 启用 Spring 的异步方法执行支持，使 @Async 注解生效
@EnableAsync
public class AsyncConfig {

    // 定义名为 "aiTaskExecutor" 的线程池 Bean，供 @Async 注解指定使用
    @Bean("aiTaskExecutor")
    public Executor aiTaskExecutor() {
        // 创建 Spring 封装的线程池任务执行器
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 设置核心线程数为 4，始终存活的线程数量
        executor.setCorePoolSize(4);
        // 设置最大线程数为 10，在任务队列满时最多可扩展到的线程数
        executor.setMaxPoolSize(10);
        // 设置任务队列容量为 50，核心线程满后任务先进入队列等待
        executor.setQueueCapacity(50);
        // 设置线程名前缀为 "ai-task-"，便于日志中识别 AI 任务线程
        executor.setThreadNamePrefix("ai-task-");
        // 初始化线程池，使其处于就绪状态
        executor.initialize();
        // 返回配置完成的执行器实例
        return executor;
    }
}
