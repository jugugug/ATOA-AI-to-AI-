// 通知类型枚举：定义系统中所有通知的类型，用于区分不同业务场景下产生的通知消息
package org.example.atoa.model.enums;

// 通知类型枚举类，每个枚举值对应一种通知场景
public enum NotificationType {
    // 匹配结果通知：AI 完成简历与职位的匹配分析后通知双方
    MATCH_RESULT,
    // 匹配成功通知：双方均同意时触发，表示匹配达成
    MATCH_SUCCESS,
    // 新推荐通知：系统为求职者推荐新职位或为招聘方推荐新候选人时触发
    NEW_RECOMMENDATION,
    // 面试邀请通知：招聘方向求职者发送面试邀请时触发
    INTERVIEW_INVITE,
    // AI 状态通知：AI 匹配引擎运行状态变更时通知用户（如开始处理、处理完成）
    AI_STATUS,
    // 系统通知：系统级别的通用通知（如维护公告、账号安全提醒等）
    SYSTEM
}
