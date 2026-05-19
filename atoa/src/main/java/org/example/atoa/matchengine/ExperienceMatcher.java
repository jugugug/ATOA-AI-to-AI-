// 经验匹配器：使用正则提取工作年限，按阶梯评分计算简历经验与职位要求的匹配度
package org.example.atoa.matchengine;

// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;

// 导入 Map 接口
import java.util.Map;
// 导入正则匹配器
import java.util.regex.Matcher;
// 导入正则编译模式
import java.util.regex.Pattern;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 经验匹配器类，提供静态方法计算经验匹配评分
public class ExperienceMatcher {

    // 年限提取正则：匹配 "3年"、"5y" 等格式的数字+年/y 标记
    private static final Pattern YEAR_PATTERN = Pattern.compile("(\\d+)\\s*[年y]");

    // 计算经验匹配评分，返回 0.0-100.0 的评分
    public static double calculate(Integer resumeYears, String jobExperienceRequired) {
        // 从职位经验要求文本中提取所需的年限数字
        int requiredYears = extractYears(jobExperienceRequired);
        // 职位无经验要求时，返回较高分 80.0（表示经验不是硬性限制）
        if (requiredYears <= 0) return 80.0;
        // 简历未提供工作年限时，返回较低分 30.0（表示信息不足）
        if (resumeYears == null) return 30.0;

        // 计算简历年限与要求年限的比值
        double ratio = (double) resumeYears / requiredYears;

        // 根据比值按阶梯评分
        double score;
        // 经验超过要求 1.5 倍，满分（经验充足）
        if (ratio >= 1.5) score = 100.0;
        // 经验达到要求，高分（完全匹配）
        else if (ratio >= 1.0) score = 90.0;
        // 经验达到要求的 70%，中等偏上分数（基本满足）
        else if (ratio >= 0.7) score = 70.0;
        // 经验达到要求的 50%，中等偏下分数（略有不足）
        else if (ratio >= 0.5) score = 50.0;
        // 经验不足要求的 50%，低分（明显不足）
        else score = 30.0;

        // 记录调试日志，显示匹配详情
        log.debug("Experience match: resume={}y, required={}y, score={}", resumeYears, requiredYears, score);
        // 返回评分
        return score;
    }

    // 从文本中提取年限数字，支持 "3年"、"5y" 等格式
    private static int extractYears(String text) {
        // 文本为空时返回 0，表示无年限要求
        if (text == null || text.isBlank()) return 0;
        // 使用正则匹配年限模式
        Matcher m = YEAR_PATTERN.matcher(text);
        // 如果找到匹配
        if (m.find()) {
            try {
                // 提取第一个捕获组（数字部分）并转换为整数
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
                // 数字格式异常时忽略，返回 0
            }
        }
        // 未匹配到年限信息，返回 0
        return 0;
    }
}
