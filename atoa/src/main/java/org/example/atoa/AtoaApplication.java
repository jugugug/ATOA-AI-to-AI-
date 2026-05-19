// Atoa应用启动类：Spring Boot应用的入口点
// @SpringBootApplication：组合注解，包含@Configuration + @EnableAutoConfiguration + @ComponentScan
//   - @Configuration：标记为配置类，可定义@Bean方法
//   - @EnableAutoConfiguration：根据依赖自动配置Spring应用
//   - @ComponentScan：自动扫描当前包及子包下的@Component/@Service/@Repository等注解
// @EnableScheduling：启用Spring定时任务支持，使@Scheduled注解生效
//   - 本项目中MatchScheduler的scheduledMatch()方法依赖此注解
// @EnableAsync：启用Spring异步方法执行支持，使@Async注解生效
//   - 本项目中MatchService的startMatch()方法依赖此注解
package org.example.atoa;

// Spring Boot应用启动类
import org.springframework.boot.SpringApplication;
// Spring Boot自动配置注解
import org.springframework.boot.autoconfigure.SpringBootApplication;
// 启用异步方法执行支持
import org.springframework.scheduling.annotation.EnableAsync;
// 启用定时任务支持
import org.springframework.scheduling.annotation.EnableScheduling;

// @SpringBootApplication：Spring Boot应用核心注解，启用自动配置和组件扫描
@SpringBootApplication
// @EnableScheduling：启用定时任务，使@Scheduled注解的方法能被Spring调度执行
@EnableScheduling
// @EnableAsync：启用异步执行，使@Async注解的方法在独立线程池中运行，不阻塞调用方
@EnableAsync
public class AtoaApplication {

    // Java应用入口方法
    // SpringApplication.run()：启动Spring Boot应用
    //   参数1：应用配置类（通常是当前类）
    //   参数2：命令行参数
    public static void main(String[] args) {
        SpringApplication.run(AtoaApplication.class, args);
    }
}
