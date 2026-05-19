// 学历匹配器：基于学历层级映射，比较简历学历与职位要求的匹配度评分
package org.example.atoa.matchengine;

// 导入 Slf4j 日志注解
import lombok.extern.slf4j.Slf4j;

// 导入 LinkedHashMap，保持学历层级注册顺序
import java.util.LinkedHashMap;
// 导入 Map 接口
import java.util.Map;

// 使用 Slf4j 注解为类自动生成日志记录器
@Slf4j
// 学历匹配器类，提供静态方法计算学历匹配评分
public class EducationMatcher {

    // 学历层级映射表：将中英文学历名称映射为数字层级（1-5），层级越高学历越高
    private static final Map<String, Integer> EDUCATION_LEVEL = new LinkedHashMap<>();

    // 静态初始化块，注册所有支持的学历名称及其对应层级
    static {
        // 高中/中专层级为 1
        EDUCATION_LEVEL.put("高中", 1);
        EDUCATION_LEVEL.put("中专", 1);
        EDUCATION_LEVEL.put("high school", 1);
        // 大专层级为 2
        EDUCATION_LEVEL.put("大专", 2);
        EDUCATION_LEVEL.put("associate", 2);
        // 本科层级为 3
        EDUCATION_LEVEL.put("本科", 3);
        EDUCATION_LEVEL.put("bachelor", 3);
        // 硕士层级为 4
        EDUCATION_LEVEL.put("硕士", 4);
        EDUCATION_LEVEL.put("master", 4);
        EDUCATION_LEVEL.put("MBA", 4);
        // 博士层级为 5
        EDUCATION_LEVEL.put("博士", 5);
        EDUCATION_LEVEL.put("phd", 5);
        EDUCATION_LEVEL.put("doctor", 5);
    }

    // 计算学历匹配评分，返回 0.0-100.0 的评分
    public static double calculate(String resumeEducation, String jobEducationRequired) {
        // 从职位要求文本中提取学历层级
        int requiredLevel = getEducationLevel(jobEducationRequired);
        // 从简历文本中提取学历层级
        int resumeLevel = getEducationLevel(resumeEducation);

        // 职位无学历要求时，返回较高分 80.0（学历不是硬性限制）
        if (requiredLevel <= 0) return 80.0;
        // 简历无法识别学历时，返回中等分 50.0（信息不明确）
        if (resumeLevel <= 0) return 50.0;

        // 根据学历层级差距评分
        double score;
        // 简历学历高于要求，满分（学历超出要求）
        if (resumeLevel > requiredLevel) score = 100.0;
        // 简历学历正好匹配要求，高分
        else if (resumeLevel == requiredLevel) score = 90.0;
        // 简历学历低一级（如要求本科、简历大专），中等偏下分数
        else if (resumeLevel == requiredLevel - 1) score = 60.0;
        // 简历学历低两级及以上，低分（明显不满足）
        else score = 30.0;

        // 记录调试日志，显示匹配详情
        log.debug("Education match: resume={}, required={}, score={}", resumeLevel, requiredLevel, score);
        // 返回评分
        return score;
    }

    // 从文本中提取学历层级，遍历映射表查找匹配的学历关键词
    private static int getEducationLevel(String text) {
        // 文本为空时返回 0，表示无法识别学历
        if (text == null || text.isBlank()) return 0;
        // 将文本转为小写，实现大小写不敏感匹配
        String lower = text.toLowerCase();
        // 遍历学历映射表，查找文本中包含的学历关键词
        for (Map.Entry<String, Integer> entry : EDUCATION_LEVEL.entrySet()) {
            // 检查文本中是否包含当前学历关键词（忽略大小写）
            if (lower.contains(entry.getKey().toLowerCase())) {
                // 返回匹配到的学历层级
                return entry.getValue();
            }
        }
        // 未匹配到任何学历关键词，返回 0
        return 0;
    }
}
