// 简历解析服务：使用 AI + 正则混合方式解析原始简历文本
// 该服务实现了简历的智能解析功能，采用"正则提取结构化数据 + AI提取非结构化数据"的混合策略
// 正则负责提取：手机号、邮箱、年龄等强结构化数据
// AI 负责提取：技能栈、项目经验、自我总结等非结构化数据
// 这种混合策略避免了完全依赖 AI 导致的结构化数据提取不准确问题
package org.example.atoa.service;

// 导入 Lombok 的 RequiredArgsConstructor 注解，自动生成包含 final 字段的构造函数
import lombok.RequiredArgsConstructor;
// 导入 Lombok 的 Slf4j 注解，自动生成日志记录器 log 对象
import lombok.extern.slf4j.Slf4j;
// 导入自定义业务异常类
import org.example.atoa.common.BusinessException;
// 导入简历响应 DTO
import org.example.atoa.model.dto.response.ResumeResponse;
// 导入简历实体类
import org.example.atoa.model.entity.Resume;
// 导入简历数据访问接口
import org.example.atoa.repository.ResumeRepository;
// 导入数据脱敏工具类
import org.example.atoa.util.DesensitizationUtil;
// 导入 LangChain4j 的 ChatLanguageModel 接口，用于调用大语言模型
import dev.langchain4j.model.chat.ChatLanguageModel;
// 导入 Spring 的 Service 注解
import org.springframework.stereotype.Service;
// 导入 Spring 的自动装配注解，支持可选注入
import org.springframework.beans.factory.annotation.Autowired;

// 导入正则表达式 Pattern 类，用于编译正则表达式
import java.util.regex.Pattern;

// 使用 Lombok 的 Slf4j 注解自动生成 log 日志记录器
@Slf4j
// 使用 Spring 的 Service 注解标记该类为业务服务组件
@Service
// 使用 RequiredArgsConstructor 注解自动生成包含 final 字段的构造函数
@RequiredArgsConstructor
// 简历解析服务类：使用 AI + 正则混合方式解析原始简历文本
public class ResumeParseService {

    // 简历数据访问接口，通过构造函数注入
    private final ResumeRepository resumeRepository;
    // LangChain4j 聊天语言模型，可选注入：当 DashScope API Key 未配置时为 null，仅使用正则解析
    @Autowired(required = false)
    private ChatLanguageModel chatModel;

    // 手机号正则表达式：匹配中国大陆手机号（1开头，第二位3-9，共11位）
    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");
    // 邮箱正则表达式：匹配标准邮箱格式
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[\\w.-]+@[\\w.-]+\\.\\w+");
    // 年龄正则表达式：匹配"年龄：XX"或"年龄:XX"格式
    private static final Pattern AGE_PATTERN = Pattern.compile("年龄[：:]\\s*(\\d{1,3})");

    // 解析简历文本方法
    // 使用 AI + 正则混合方式解析原始简历文本，返回结构化的简历响应
    // 正则提取手机号、邮箱、年龄等强结构化数据
    // AI 提取姓名、学历、院校、技能、经验、期望薪资、期望职位、自我总结等非结构化数据
    // @param rawText 原始简历文本内容
    // @return ResumeResponse 解析后的简历响应 DTO
    public ResumeResponse parseResumeText(String rawText) {
        // 记录开始解析简历的日志
        log.info("Starting resume parsing");

        // 使用正则提取手机号
        String phone = extractByPattern(rawText, PHONE_PATTERN);
        // 使用正则提取邮箱
        String email = extractByPattern(rawText, EMAIL_PATTERN);
        // 使用正则提取年龄
        String age = extractByGroup(rawText, AGE_PATTERN);

        // 检查 AI 模型是否可用，如果不可用则仅返回正则提取结果
        if (chatModel == null) {
            // 记录警告日志，提示 AI 模型不可用，仅使用正则解析
            log.warn("AI model not available, using regex-only parsing");
            // 仅使用正则提取的结果构建简历响应
            return ResumeResponse.builder()
                    .phone(phone)
                    .email(email)
                    .age(age != null ? Integer.parseInt(age) : null)
                    .build();
        }

        // 构建 AI 解析提示词，要求 AI 以 JSON 格式返回解析结果
        // 提示词明确要求 AI 只返回 JSON，不包含其他文本
        String prompt = """
                请从以下简历文本中提取信息，以JSON格式返回，字段如下：
                - name: 姓名
                - education: 学历
                - university: 院校
                - skills: 技能（逗号分隔）
                - experience: 项目/工作经验
                - expectedSalary: 期望薪资
                - expectedPosition: 期望职位
                - selfSummary: 自我总结
                
                简历文本：
                %s
                
                请只返回JSON，不要包含其他文本。
                """.formatted(rawText);

        // 调用 AI 模型进行解析，获取 JSON 格式的解析结果
        String aiResponse = chatModel.generate(prompt);
        // 记录 AI 解析完成的日志
        log.info("AI resume parsing completed");

        // 使用 Builder 模式构建简历响应 DTO
        return ResumeResponse.builder()
                // 设置姓名（AI 提取）
                .name(extractJsonField(aiResponse, "name"))
                // 设置手机号（正则提取）
                .phone(phone)
                // 设置邮箱（正则提取）
                .email(email)
                // 设置年龄（正则提取）
                .age(age != null ? Integer.parseInt(age) : null)
                // 设置学历（AI 提取）
                .education(extractJsonField(aiResponse, "education"))
                // 设置院校（AI 提取）
                .university(extractJsonField(aiResponse, "university"))
                // 设置技能（AI 提取）
                .skills(extractJsonField(aiResponse, "skills"))
                // 设置经验（AI 提取）
                .experience(extractJsonField(aiResponse, "experience"))
                // 设置期望薪资（AI 提取）
                .expectedSalary(extractJsonField(aiResponse, "expectedSalary"))
                // 设置期望职位（AI 提取）
                .expectedPosition(extractJsonField(aiResponse, "expectedPosition"))
                // 设置自我总结（AI 提取）
                .selfSummary(extractJsonField(aiResponse, "selfSummary"))
                // 完成构建
                .build();
    }

    // 使用正则表达式提取第一个匹配项的私有方法
    // 在文本中查找第一个匹配正则表达式的子串
    // @param text 待搜索的文本
    // @param pattern 编译好的正则表达式
    // @return String 第一个匹配的子串，如果没有匹配则返回 null
    private String extractByPattern(String text, Pattern pattern) {
        // 创建正则匹配器
        var matcher = pattern.matcher(text);
        // 如果找到匹配项，返回第一个匹配的子串
        if (matcher.find()) {
            // 返回匹配的子串
            return matcher.group();
        }
        // 没有匹配项，返回 null
        return null;
    }

    // 使用正则表达式提取捕获组的私有方法
    // 在文本中查找第一个匹配正则表达式的捕获组内容
    // @param text 待搜索的文本
    // @param pattern 编译好的正则表达式（必须包含至少一个捕获组）
    // @return String 第一个捕获组的内容，如果没有匹配则返回 null
    private String extractByGroup(String text, Pattern pattern) {
        // 创建正则匹配器
        var matcher = pattern.matcher(text);
        // 如果找到匹配项，返回第一个捕获组的内容
        if (matcher.find()) {
            // 返回第一个捕获组（group(1)）的内容
            return matcher.group(1);
        }
        // 没有匹配项，返回 null
        return null;
    }

    // 从 AI 返回的 JSON 字符串中提取指定字段值的私有方法
    // 使用简单的字符串匹配方式提取 JSON 字段值
    // 注意：此方法不使用 JSON 解析库，仅适用于 AI 返回的简单 JSON 格式
    // @param json AI 返回的 JSON 字符串
    // @param field 要提取的字段名
    // @return String 字段值，如果字段不存在则返回 null
    private String extractJsonField(String json, String field) {
        try {
            // 构建字段搜索模式："field":"
            String searchKey = "\"" + field + "\":\"";
            // 查找字段名在 JSON 字符串中的位置
            int startIndex = json.indexOf(searchKey);
            // 如果找不到字段名，返回 null
            if (startIndex == -1) {
                // 字段不存在，返回 null
                return null;
            }
            // 计算字段值的起始位置（跳过 "field":" 部分）
            startIndex += searchKey.length();
            // 查找字段值的结束位置（下一个双引号）
            int endIndex = json.indexOf("\"", startIndex);
            // 如果找不到结束位置，返回 null
            if (endIndex == -1) {
                // 结束位置不存在，返回 null
                return null;
            }
            // 提取并返回字段值
            return json.substring(startIndex, endIndex);
        } catch (Exception e) {
            // 捕获解析过程中的异常，记录警告日志
            log.warn("Failed to extract JSON field: {}", field);
            // 解析失败，返回 null
            return null;
        }
    }
}
