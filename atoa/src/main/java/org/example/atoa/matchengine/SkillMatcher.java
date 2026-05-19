// 技能匹配器：基于 Token 集合交集计算简历技能与职位要求的匹配度评分
package org.example.atoa.matchengine;

// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;

// 导入 Set 集合接口
import java.util.*;
// 导入流收集器
import java.util.stream.Collectors;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 技能匹配器类，提供静态方法计算技能匹配评分
public class SkillMatcher {

    // 计算技能匹配评分，返回 0.0-100.0 的评分
    public static double calculate(String resumeSkills, String jobSkillsRequired) {
        // 简历技能为空时，无法匹配，返回最低分 0.0
        if (resumeSkills == null || resumeSkills.isBlank()) return 0.0;
        // 职位技能要求为空时，无法对比，返回中等分 50.0（表示不确定）
        if (jobSkillsRequired == null || jobSkillsRequired.isBlank()) return 50.0;

        // 将简历技能文本分词为小写 Token 集合
        Set<String> resumeSet = tokenize(resumeSkills);
        // 将职位技能要求文本分词为小写 Token 集合
        Set<String> jobSet = tokenize(jobSkillsRequired);

        // 职位技能要求分词后为空，返回中等分
        if (jobSet.isEmpty()) return 50.0;
        // 简历技能分词后为空，返回最低分
        if (resumeSet.isEmpty()) return 0.0;

        // 统计职位要求中有多少技能在简历中存在（交集大小）
        long matched = jobSet.stream()
                // 过滤出简历中也包含的技能
                .filter(resumeSet::contains)
                // 计数
                .count();

        // 计算匹配率 = 匹配数 / 职位要求数 * 100，转换为百分制评分
        double score = ((double) matched / jobSet.size()) * 100.0;
        // 记录调试日志，显示匹配详情
        log.debug("Skill match: {}/{} = {}%", matched, jobSet.size(), String.format("%.1f", score));
        // 四舍五入到一位小数后返回
        return Math.round(score * 10.0) / 10.0;
    }

    // 将技能文本分词为小写 Token 集合，支持多种分隔符
    private static Set<String> tokenize(String text) {
        // 按常见分隔符（逗号、分号、斜杠、竖线、空白）拆分文本
        return Arrays.stream(text.toLowerCase().split("[,;，；/|\\s]+"))
                // 去除每个 Token 的首尾空白
                .map(String::trim)
                // 过滤掉空字符串和单字符（单字符通常不是有效技能名）
                .filter(s -> !s.isEmpty() && s.length() > 1)
                // 收集为 Set 集合（自动去重）
                .collect(Collectors.toSet());
    }
}
