// DashScope 配置类：配置阿里云 DashScope AI 模型的连接参数，为 LangChain4j 提供对话模型 Bean
package org.example.atoa.config;

// 导入 LangChain4j 的对话语言模型接口，用于与 AI 模型进行交互
import dev.langchain4j.model.chat.ChatLanguageModel;
// 导入 LangChain4j 的通义千问聊天模型实现类
import dev.langchain4j.model.dashscope.QwenChatModel;
// 导入 Slf4j 日志注解，自动生成 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入 Spring 的值注入注解，用于从配置文件读取属性
import org.springframework.beans.factory.annotation.Value;
// 导入 Spring 的 Bean 定义注解
import org.springframework.context.annotation.Bean;
// 导入 Spring 的配置类注解
import org.springframework.context.annotation.Configuration;
// 导入 Spring 的条件注解，基于 SpEL 表达式判断是否创建 Bean
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 标记该类为 Spring 配置类，容器启动时会处理其中的 Bean 定义
@Configuration
public class DashScopeConfig {

    // 从 application.yml 中读取 dashscope.api-key 配置项，默认值为空字符串
    @Value("${dashscope.api-key:}")
    private String apiKey;

    // 定义 ChatLanguageModel 类型的 Bean，供其他组件注入使用
    // 仅在 dashscope.api-key 配置项存在且非空白时才创建该 Bean
    @Bean
    @ConditionalOnExpression("!'${dashscope.api-key:}'.isEmpty()")
    public ChatLanguageModel qwenChatModel() {
        // API Key 已配置，构建并返回通义千问聊天模型实例
        log.info("DashScope API Key configured, initializing QwenChatModel");
        return QwenChatModel.builder()
                // 设置阿里云 DashScope 的 API Key 用于鉴权
                .apiKey(apiKey)
                // 指定使用的模型名称为 glm-5（通义千问快速版，兼顾速度与效果）
                .modelName("glm-5")
                // 完成构建
                .build();
    }
}
