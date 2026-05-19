// 匹配状态枚举：定义 AI 匹配流程的七个阶段状态，用于追踪和展示匹配进度
package org.example.atoa.model.enums;

// 匹配状态枚举类，每个枚举值对应匹配工作流中的一个阶段
public enum MatchStatus {
    // 待处理：匹配任务刚创建，尚未开始 AI 分析
    PENDING,
    // 求职者侧已评估：AI 已完成从求职者角度对职位的评估（评分、意愿、风险分析）
    SEEKER_EVALUATED,
    // 招聘方已初筛：AI 已完成从招聘方角度对简历的初筛（评分、是否通过、风险分析）
    RECRUITER_SCREENED,
    // AI 对话已完成：双方 AI Agent 已完成多轮对话协商，达成初步共识
    CONVERSATION_COMPLETED,
    // 已推荐：综合评估通过，系统向双方发送推荐通知
    RECOMMENDED,
    // 已拒绝：任一方评估不通过或 AI 对话未达成共识，匹配终止
    REJECTED,
    // 已安排面试：双方同意匹配结果后，招聘方发起面试安排
    INTERVIEW_SCHEDULED
}
