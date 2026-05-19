// 候选人过滤器：基于规则的粗筛算法，用于在AI精筛之前快速过滤掉明显不匹配的简历
// 核心思路：仿照字节跳动"让内容去寻找匹配人群"的推荐逻辑，通过五维度打分（职位、学历、经验、薪资、技能）
// 对每个岗位自动筛选合适的求职者，大幅减少进入AI精筛的简历数量，降低AI调用成本
package org.example.atoa.matchengine;

// SLF4J日志门面，用于记录调试和运行信息
import lombok.extern.slf4j.Slf4j;
// 岗位实体类，包含职位标题、学历要求、经验要求、薪资范围、技能要求等字段
import org.example.atoa.model.entity.JobPosting;
// 简历实体类，包含期望职位、学历、工作年限、期望薪资、技能等字段
import org.example.atoa.model.entity.Resume;

import java.util.*;
// Stream收集器，用于将Stream结果转换为List等集合
import java.util.stream.Collectors;

// @Slf4j注解由Lombok自动生成log对象，等价于 private static final Logger log = LoggerFactory.getLogger(CandidateFilter.class)
@Slf4j
// 工具类设计为纯静态方法，不需要实例化，所有方法通过类名直接调用
public class CandidateFilter {

    // 粗筛通过阈值：总分低于40分的候选人将被淘汰，不会进入AI精筛阶段
    // 阈值设定为40分（满分100分），即五维度平均每项至少8分才能通过
    private static final double PASS_THRESHOLD = 40.0;

    // 每个岗位最多保留的候选人数量，取粗筛得分最高的前10名
    // 限制数量是为了避免AI精筛阶段任务过多，同时保证质量
    private static final int TOP_N = 10;

    // 学历等级映射表：将中文的学历描述转换为数字等级，便于比较高低
    // 使用LinkedHashMap保持插入顺序，虽然此处顺序不影响逻辑，但方便阅读
    private static final Map<String, Integer> EDUCATION_LEVEL = new LinkedHashMap<>();

    // 静态初始化块：在类加载时执行，初始化学历等级映射
    static {
        EDUCATION_LEVEL.put("高中", 1);   // 高中学历等级为1
        EDUCATION_LEVEL.put("中专", 1);   // 中专学历与高中同等级
        EDUCATION_LEVEL.put("大专", 2);   // 大专学历等级为2
        EDUCATION_LEVEL.put("本科", 3);   // 本科学历等级为3
        EDUCATION_LEVEL.put("硕士", 4);   // 硕士学历等级为4
        EDUCATION_LEVEL.put("博士", 5);   // 博士学历等级为5
    }

    // ========== 候选人评分结果类（岗位找人场景） ==========
    // 封装一份简历对某个岗位的五维度评分结果，不可变对象
    public static class CandidateScore {
        // 被评分的简历对象
        private final Resume resume;
        // 五维度得分之和，满分100分（每维度满分20分）
        private final double totalScore;
        // 职位匹配度得分，衡量求职者期望职位与岗位标题的匹配程度
        private final double positionScore;
        // 学历匹配度得分，衡量求职者学历是否满足岗位学历要求
        private final double educationScore;
        // 经验匹配度得分，衡量求职者工作年限是否满足岗位经验要求
        private final double experienceScore;
        // 薪资匹配度得分，衡量求职者期望薪资与岗位薪资范围的重叠程度
        private final double salaryScore;
        // 技能匹配度得分，衡量求职者技能与岗位技能要求的重叠比例
        private final double skillScore;

        // 构造函数：传入简历对象和六项评分，所有字段不可修改
        public CandidateScore(Resume resume, double totalScore,
                              double positionScore, double educationScore,
                              double experienceScore, double salaryScore, double skillScore) {
            this.resume = resume;                       // 保存简历引用
            this.totalScore = totalScore;               // 保存总分
            this.positionScore = positionScore;         // 保存职位匹配分
            this.educationScore = educationScore;       // 保存学历匹配分
            this.experienceScore = experienceScore;     // 保存经验匹配分
            this.salaryScore = salaryScore;             // 保存薪资匹配分
            this.skillScore = skillScore;               // 保存技能匹配分
        }

        // 以下为各字段的getter方法，用于外部读取评分详情
        public Resume getResume() { return resume; }                   // 获取简历对象
        public double getTotalScore() { return totalScore; }           // 获取总分
        public double getPositionScore() { return positionScore; }     // 获取职位匹配分
        public double getEducationScore() { return educationScore; }   // 获取学历匹配分
        public double getExperienceScore() { return experienceScore; } // 获取经验匹配分
        public double getSalaryScore() { return salaryScore; }         // 获取薪资匹配分
        public double getSkillScore() { return skillScore; }           // 获取技能匹配分
    }

    // ========== 岗位评分结果类（人找岗位场景） ==========
    // 封装一个岗位对某个求职者的五维度评分结果，结构与CandidateScore对称
    public static class JobCandidateScore {
        // 被评分的岗位对象
        private final JobPosting job;
        // 五维度得分之和，满分100分
        private final double totalScore;
        // 职位匹配度得分
        private final double positionScore;
        // 学历匹配度得分
        private final double educationScore;
        // 经验匹配度得分
        private final double experienceScore;
        // 薪资匹配度得分
        private final double salaryScore;
        // 技能匹配度得分
        private final double skillScore;

        // 构造函数：传入岗位对象和六项评分，所有字段不可修改
        public JobCandidateScore(JobPosting job, double totalScore,
                                 double positionScore, double educationScore,
                                 double experienceScore, double salaryScore, double skillScore) {
            this.job = job;                             // 保存岗位引用
            this.totalScore = totalScore;               // 保存总分
            this.positionScore = positionScore;         // 保存职位匹配分
            this.educationScore = educationScore;       // 保存学历匹配分
            this.experienceScore = experienceScore;     // 保存经验匹配分
            this.salaryScore = salaryScore;             // 保存薪资匹配分
            this.skillScore = skillScore;               // 保存技能匹配分
        }

        // 以下为各字段的getter方法
        public JobPosting getJob() { return job; }                     // 获取岗位对象
        public double getTotalScore() { return totalScore; }           // 获取总分
        public double getPositionScore() { return positionScore; }     // 获取职位匹配分
        public double getEducationScore() { return educationScore; }   // 获取学历匹配分
        public double getExperienceScore() { return experienceScore; } // 获取经验匹配分
        public double getSalaryScore() { return salaryScore; }         // 获取薪资匹配分
        public double getSkillScore() { return skillScore; }           // 获取技能匹配分
    }

    // ========== 岗位找人：为某个岗位从简历池中筛选合适的候选人 ==========
    // 使用场景：定时任务/招聘方触发，为某个岗位寻找匹配的求职者
    // 流程：对所有简历打分 → 过滤低于阈值的 → 按总分降序排列 → 取前N名
    public static List<CandidateScore> filterCandidates(JobPosting job, List<Resume> resumes) {
        return resumes.stream()                                                    // 将简历列表转为Stream
                .map(resume -> scoreCandidate(job, resume))                         // 对每份简历计算五维度评分
                .filter(cs -> cs.getTotalScore() >= PASS_THRESHOLD)                // 过滤掉总分低于40分的候选人
                .sorted(Comparator.comparingDouble(CandidateScore::getTotalScore)  // 按总分降序排列
                        .reversed())                                                // reversed()表示从高到低
                .limit(TOP_N)                                                       // 只保留前10名
                .collect(Collectors.toList());                                      // 收集为List返回
    }

    // ========== 人找岗位：为某个求职者从岗位池中筛选合适的岗位 ==========
    // 使用场景：求职者手动触发"开始AI匹配"，为该求职者寻找匹配的岗位
    // 流程与filterCandidates对称：对所有岗位打分 → 过滤 → 排序 → 取前N
    public static List<JobCandidateScore> filterJobs(Resume resume, List<JobPosting> jobs) {
        return jobs.stream()                                                        // 将岗位列表转为Stream
                .map(job -> scoreJob(resume, job))                                  // 对每个岗位计算五维度评分
                .filter(js -> js.getTotalScore() >= PASS_THRESHOLD)                // 过滤掉总分低于40分的岗位
                .sorted(Comparator.comparingDouble(JobCandidateScore::getTotalScore)// 按总分降序排列
                        .reversed())                                                // reversed()表示从高到低
                .limit(TOP_N)                                                       // 只保留前10名
                .collect(Collectors.toList());                                      // 收集为List返回
    }

    // ========== 对单份简历计算五维度评分（岗位找人场景） ==========
    // 分别计算职位、学历、经验、薪资、技能五个维度的匹配度得分，每项满分20分
    public static CandidateScore scoreCandidate(JobPosting job, Resume resume) {
        // 职位匹配度：比较求职者期望职位与岗位标题的关键词重叠率
        double posScore = positionMatch(resume.getExpectedPosition(), job.getTitle());
        // 学历匹配度：比较求职者学历等级与岗位学历要求
        double eduScore = educationMatch(resume.getEducation(), job.getEducationRequired());
        // 经验匹配度：比较求职者工作年限与岗位经验要求
        double expScore = experienceMatch(resume.getYearsOfExperience(), job.getExperienceRequired());
        // 薪资匹配度：比较求职者期望薪资与岗位薪资范围的重叠程度
        double salScore = salaryMatch(resume.getExpectedSalary(), job.getSalaryRange());
        // 技能匹配度：比较求职者技能与岗位技能要求的重叠比例
        double skillScore = skillMatch(resume.getSkills(), job.getSkillsRequired());

        // 五维度得分求和，总分满分100分
        double total = posScore + eduScore + expScore + salScore + skillScore;

        // 记录调试日志，输出每个维度的得分和总分，便于排查匹配结果
        // 使用String.format("%.1f", ...)将double格式化为一位小数，因为SLF4J不支持{:.1f}语法
        log.debug("CandidateFilter: resume={}, job={}, pos={} edu={} exp={} sal={} skill={} total={}",
                resume.getId(), job.getId(),                                       // 简历ID和岗位ID
                String.format("%.1f", posScore), String.format("%.1f", eduScore),  // 职位分和学历分
                String.format("%.1f", expScore), String.format("%.1f", salScore),  // 经验分和薪资分
                String.format("%.1f", skillScore), String.format("%.1f", total));  // 技能分和总分

        // 封装评分结果为不可变对象返回
        return new CandidateScore(resume, total, posScore, eduScore, expScore, salScore, skillScore);
    }

    // ========== 对单个岗位计算五维度评分（人找岗位场景） ==========
    // 复用scoreCandidate的打分逻辑，只是将结果封装为JobCandidateScore（持有岗位引用而非简历引用）
    public static JobCandidateScore scoreJob(Resume resume, JobPosting job) {
        // 调用scoreCandidate获取评分，两个参数顺序互换不影响五维度打分逻辑
        CandidateScore cs = scoreCandidate(job, resume);
        // 将CandidateScore转换为JobCandidateScore，字段含义相同，只是持有对象不同
        return new JobCandidateScore(job, cs.getTotalScore(),
                cs.getPositionScore(), cs.getEducationScore(),
                cs.getExperienceScore(), cs.getSalaryScore(), cs.getSkillScore());
    }

    // ========== 职位匹配度计算 ==========
    // 比较求职者期望职位与岗位标题的关键词重叠率，满分20分
    static double positionMatch(String expectedPosition, String jobTitle) {
        // 如果期望职位为空或纯空白，无法判断，给予中间分10分（不惩罚也不奖励）
        if (expectedPosition == null || expectedPosition.isBlank()) return 10.0;
        // 如果岗位标题为空或纯空白，同样给予中间分
        if (jobTitle == null || jobTitle.isBlank()) return 10.0;

        // 将期望职位文本分词为关键词集合，如"Java开发工程师" → {"java", "开发", "工程师"}
        Set<String> posTokens = tokenize(expectedPosition);
        // 将岗位标题文本分词为关键词集合
        Set<String> jobTokens = tokenize(jobTitle);

        // 如果任一方分词结果为空，给予低分5分（信息不足，倾向保守）
        if (posTokens.isEmpty() || jobTokens.isEmpty()) return 5.0;

        // 计算两个关键词集合的交集大小：岗位关键词中有多少在期望职位中出现
        long overlap = jobTokens.stream().filter(posTokens::contains).count();
        // 计算重叠率 = 交集大小 / 岗位关键词总数
        double ratio = (double) overlap / jobTokens.size();

        // 根据重叠率分级打分：重叠率越高，匹配度越高
        if (ratio >= 0.8) return 20.0;    // 80%以上关键词重叠，满分
        if (ratio >= 0.5) return 15.0;    // 50%-80%重叠，高分
        if (ratio >= 0.3) return 10.0;    // 30%-50%重叠，中等分数
        return 3.0;                        // 低于30%重叠，低分
    }

    // ========== 学历匹配度计算 ==========
    // 比较求职者学历等级与岗位学历要求，满分20分
    static double educationMatch(String resumeEdu, String jobEduRequired) {
        // 将岗位要求的学历文本转换为数字等级，如"本科" → 3
        int requiredLevel = getEducationLevel(jobEduRequired);
        // 将求职者的学历文本转换为数字等级
        int resumeLevel = getEducationLevel(resumeEdu);

        // 如果岗位没有学历要求，给予较高分16分（不设门槛，大部分人都满足）
        if (requiredLevel <= 0) return 16.0;
        // 如果求职者学历信息缺失，给予中间分10分（信息不足，不直接淘汰）
        if (resumeLevel <= 0) return 10.0;

        // 根据学历等级差距分级打分
        if (resumeLevel > requiredLevel) return 20.0;    // 学历高于要求，满分（如要求本科，求职者硕士）
        if (resumeLevel == requiredLevel) return 18.0;   // 学历恰好匹配，高分
        if (resumeLevel == requiredLevel - 1) return 12.0; // 学历低一档，中等分数（如要求本科，求职者大专）
        return 4.0;                                       // 学历差距两档及以上，低分
    }

    // ========== 经验匹配度计算 ==========
    // 比较求职者工作年限与岗位经验要求，满分20分
    static double experienceMatch(Integer resumeYears, String jobExpRequired) {
        // 从岗位经验要求文本中提取数字年限，如"3年" → 3
        int requiredYears = extractYears(jobExpRequired);

        // 如果岗位没有经验要求，给予较高分16分
        if (requiredYears <= 0) return 16.0;
        // 如果求职者未填写工作年限，给予低分6分（经验是重要指标，缺失影响较大）
        if (resumeYears == null) return 6.0;

        // 计算经验比值 = 求职者年限 / 要求年限
        double ratio = (double) resumeYears / requiredYears;

        // 根据经验比值分级打分
        if (ratio >= 1.5) return 20.0;    // 经验超出要求50%以上，满分（资深候选人）
        if (ratio >= 1.0) return 18.0;    // 经验恰好满足要求，高分
        if (ratio >= 0.7) return 14.0;    // 经验达到要求的70%，中等偏上
        if (ratio >= 0.5) return 10.0;    // 经验达到要求的一半，中等
        return 4.0;                        // 经验不足一半，低分
    }

    // ========== 薪资匹配度计算 ==========
    // 比较求职者期望薪资与岗位薪资范围的重叠程度，满分20分
    static double salaryMatch(String expectedSalary, String salaryRange) {
        // 如果期望薪资为空，无法判断，给予中间分
        if (expectedSalary == null || expectedSalary.isBlank()) return 10.0;
        // 如果岗位薪资范围为空，同样给予中间分
        if (salaryRange == null || salaryRange.isBlank()) return 10.0;

        // 解析期望薪资为[最低, 最高]数组，如"20k-30k" → [20, 30]
        int[] expected = parseSalaryRange(expectedSalary);
        // 解析岗位薪资范围为[最低, 最高]数组
        int[] offered = parseSalaryRange(salaryRange);

        // 如果任一方解析失败，给予中间分
        if (expected == null || offered == null) return 10.0;

        // 取期望薪资的最低值（求职者能接受的最低薪资）
        int expectedLow = expected[0];
        // 取岗位薪资的最低值
        int offeredLow = offered[0];
        // 取岗位薪资的最高值
        int offeredHigh = offered[1];

        // 情况1：期望最低值在岗位薪资范围内，完美匹配，满分
        if (expectedLow <= offeredHigh && expectedLow >= offeredLow) return 20.0;
        // 情况2：期望薪资低于岗位最低值，求职者要求不高，高分（对企业有利）
        if (expectedLow < offeredLow) return 16.0;

        // 情况3：期望薪资超出岗位最高值，计算超出比例
        double exceedRatio = (double) (expectedLow - offeredHigh) / offeredHigh;
        // 超出10%以内，仍可接受，中等偏上分数
        if (exceedRatio <= 0.1) return 12.0;
        // 超出10%-20%，匹配度较低
        if (exceedRatio <= 0.2) return 6.0;
        // 超出20%以上，基本不匹配，极低分
        return 2.0;
    }

    // ========== 技能匹配度计算 ==========
    // 委托给SkillMatcher工具类计算技能重叠比例，然后转换为20分制
    static double skillMatch(String resumeSkills, String jobSkillsRequired) {
        // SkillMatcher.calculate返回0-100的百分比分数
        double raw = SkillMatcher.calculate(resumeSkills, jobSkillsRequired);
        // 将百分比转换为20分制：如80% → 80/100*20 = 16分
        return raw / 100.0 * 20.0;
    }

    // ========== 文本分词工具方法 ==========
    // 将文本按常见分隔符拆分为关键词集合，用于职位匹配度计算
    private static Set<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase()                  // 转为小写，实现大小写不敏感匹配
                        .split("[,;，；/|\\s·]+"))              // 按逗号、分号、斜杠、空格等分隔符拆分
                .map(String::trim)                               // 去除每个token的前后空白
                .filter(s -> !s.isEmpty() && s.length() > 1)    // 过滤掉空字符串和单字符（单字符无匹配意义）
                .collect(Collectors.toSet());                    // 收集为Set去重
    }

    // ========== 学历等级转换工具方法 ==========
    // 将学历文本转换为数字等级，如"本科" → 3，"硕士" → 4
    private static int getEducationLevel(String text) {
        // 如果文本为空或纯空白，返回0表示无法识别
        if (text == null || text.isBlank()) return 0;
        // 转为小写进行匹配
        String lower = text.toLowerCase();
        // 遍历学历等级映射表，检查文本中是否包含某个学历关键词
        for (Map.Entry<String, Integer> entry : EDUCATION_LEVEL.entrySet()) {
            if (lower.contains(entry.getKey().toLowerCase())) {  // 使用contains而非equals，因为文本可能包含额外描述
                return entry.getValue();                          // 返回对应的等级数字
            }
        }
        // 文本中不包含任何已知学历关键词，返回0
        return 0;
    }

    // ========== 经验年限提取工具方法 ==========
    // 从经验要求文本中提取数字年限，如"3年" → 3，"5y" → 5
    private static int extractYears(String text) {
        // 如果文本为空，返回0
        if (text == null || text.isBlank()) return 0;
        // 使用正则表达式匹配"数字+年/y"的模式
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*[年y]").matcher(text);
        if (m.find()) {  // 如果找到匹配
            try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ignored) {}  // 提取数字部分
        }
        // 未找到匹配，返回0
        return 0;
    }

    // ========== 薪资范围解析工具方法 ==========
    // 将薪资文本解析为[最低值, 最高值]数组，如"25k-50k" → [25, 50]，"2万-3万" → [20, 30]
    private static int[] parseSalaryRange(String text) {
        try {
            // 先移除"k"、"K"、"万"等单位字符，保留纯数字和分隔符
            String cleaned = text.replaceAll("[kK万]", "");
            // 尝试匹配"数字-数字"的范围格式，如"25-50"
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*[-~到至]\\s*(\\d+)").matcher(cleaned);
            if (m.find()) {
                int low = Integer.parseInt(m.group(1));   // 提取范围下限
                int high = Integer.parseInt(m.group(2));  // 提取范围上限
                // 如果原始文本包含"万"，则乘以10转换为k单位（1万=10k）
                if (text.contains("万")) { low *= 10; high *= 10; }
                return new int[]{low, high};              // 返回[下限, 上限]
            }
            // 如果没有范围格式，尝试匹配单个数字
            m = java.util.regex.Pattern.compile("(\\d+)").matcher(cleaned);
            if (m.find()) {
                int val = Integer.parseInt(m.group(1));   // 提取数字
                if (text.contains("万")) val *= 10;       // 万转k
                return new int[]{val, val};               // 上下限相同
            }
        } catch (Exception e) {
            // 解析失败时记录调试日志，不影响主流程
            log.debug("Failed to parse salary: {}", text);
        }
        // 所有解析尝试均失败，返回null
        return null;
    }
}
