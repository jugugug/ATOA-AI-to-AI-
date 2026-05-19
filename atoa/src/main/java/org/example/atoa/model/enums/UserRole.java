// 用户角色枚举：定义系统中用户的两种角色类型——求职者和招聘方，用于权限控制和业务逻辑分支判断
package org.example.atoa.model.enums;

// 用户角色枚举类，每个枚举值对应一种系统角色
public enum UserRole {
    // 求职者角色：可创建简历、查看匹配结果、投递职位
    SEEKER,
    // 招聘方角色：可发布职位、查看候选人匹配、发起面试邀请
    RECRUITER
}
