<div align="center">

<!-- 项目徽章区 -->
<img src="https://img.shields.io/badge/Spring%20Boot-3.5.14-6DB33F?logo=springboot&logoColor=white&style=for-the-badge" alt="Spring Boot">
<img src="https://img.shields.io/badge/Vue%203-4FC08D?logo=vuedotjs&logoColor=white&style=for-the-badge" alt="Vue 3">
<img src="https://img.shields.io/badge/LangGraph4j-1.6.0-FF6F61?style=for-the-badge" alt="LangGraph4j">
<img src="https://img.shields.io/badge/LangChain4j-0.36.2-1C3C3C?style=for-the-badge" alt="LangChain4j">
<img src="https://img.shields.io/badge/DashScope-Aliyun-FF6A00?style=for-the-badge" alt="DashScope">

<!-- 项目标题 -->
<h1>🎭 ATOA — AI to AI 智能招聘平台</h1>
<p><em>当求职者的数字分身遇见招聘方的数字分身，招聘从此不同</em></p>
<p><em>When the seeker's digital twin meets the recruiter's digital twin, recruitment is reimagined</em></p>

<!-- 动态分隔线 -->
<img src="https://capsule-render.vercel.app/api?type=rect&color=gradient&customColorList=6,11,20&height=3&section=header&reversal=false" width="100%">

</div>

<!-- 语言切换提示 -->
<div align="right">
  <sub>🇨🇳 中文 | <a href="#english-version">🇺🇸 English below ↓</a></sub>
</div>

---

<a id="chinese-version"></a>
## 🌌 灵感来源 | Inspiration

> **"未来不是人用 AI，而是人的数字分身用 AI。"**
>
> *The future is not humans using AI, but human digital twins using AI.*

受 **心识宇宙 (Mindverse) [SecondMe](https://secondme.io)** 数字分身理念的启发，本项目探索了一种全新的招聘范式——**让 AI Agent 成为人类的数字分身，在招聘场景中自主协作**。

Inspired by the digital twin concept from **Mindverse [SecondMe](https://secondme.io)**, this project explores a new recruitment paradigm — **letting AI Agents serve as human digital twins that autonomously collaborate in the hiring process**.

在 SecondMe 的愿景中，每个人都拥有一个持续学习、代表自己利益的 AI 分身。我们将这一理念落地到招聘领域：

In SecondMe's vision, everyone has an AI twin that continuously learns and represents their interests. We bring this concept to recruitment:

- **👤 求职者数字分身 (Seeker Agent)** — 理解你的技能、经验与职业诉求，主动寻找匹配岗位，与招聘方 AI 谈判
  <br>*Understands your skills, experience, and career goals; proactively seeks matching positions and negotiates with recruiter agents*

- **🏢 招聘方数字分身 (Recruiter Agent)** — 理解岗位需求与公司文化，筛选候选人，与求职者 AI 深度沟通
  <br>*Understands job requirements and company culture; screens candidates and engages in deep conversations with seeker agents*

- **🤝 A2A (Agent-to-Agent) 协作** — 两个 AI 分身自主完成匹配评估、风险分析、双向决策，人类只需在最终环节确认
  <br>*Two AI twins autonomously complete matching evaluation, risk analysis, and bidirectional decision-making — humans only need to confirm at the final step*

这不仅是自动化，而是**招聘流程的范式转移** — 从"人找岗位"到"AI 分身代理一切"。

This is not merely automation, but a **paradigm shift in recruitment** — from "humans searching for jobs" to "AI twins handling everything".

---

## ✨ 六大核心亮点 | Core Highlights

<table>
<tr>
<td width="50%">

### 🧠 1. AI-to-AI 双向匹配引擎
**AI-to-AI Bidirectional Matching Engine**

基于 **LangGraph4j** 构建的四节点有状态工作流：
规则匹配 → AI 分析 → 风险分析 → 分数聚合

A four-node stateful workflow built on **LangGraph4j**:
Rule Matching → AI Analysis → Risk Analysis → Score Aggregation

</td>
<td width="50%">

### 🛡️ 2. AI 幻觉与偏见对抗
**AI Hallucination & Bias Resistance**

独立风险分析节点强制 AI 输出劣势与风险，避免模型奉承倾向导致评分虚高。

An independent risk analysis node forces AI to output weaknesses and risks, preventing inflated scores from model sycophancy.

</td>
</tr>
<tr>
<td width="50%">

### 🔍 3. AI + 正则混合简历解析
**AI + Regex Hybrid Resume Parsing**

分层提取策略：正则处理强结构化数据（手机号、邮箱），AI 处理非结构化数据（技能、经验），结果可编辑校验。

Layered extraction: regex for structured data (phone, email), AI for unstructured data (skills, experience), with editable verification.

</td>
<td width="50%">

### 🔒 4. 分级数据脱敏保护
**Graded Data Desensitization**

求职者敏感信息在 AI 匹配阶段自动脱敏（张* / 138****5678），招聘方确认面试后才解除脱敏。

Sensitive seeker information is automatically desensitized during AI matching (Zhang* / 138****5678), only revealed after the recruiter confirms an interview.

</td>
</tr>
<tr>
<td width="50%">

### ⚡ 5. SSE 实时流式推送
**SSE Real-time Streaming**

基于 **Undertow NIO** 的高并发长连接，AI 工作流进度、对话内容、匹配结果实时推送到前端。

High-concurrency long connections via **Undertow NIO**; AI workflow progress, conversations, and match results stream to the frontend in real-time.

</td>
<td width="50%">

### 🔄 6. 数据库连接容灾
**Database Connection Resilience**

健康检查 + 重试逻辑 + 优雅降级，确保 AI 工作流在数据库异常时仍可正常响应。

Health checks + retry logic + graceful degradation ensure AI workflows remain responsive even during database anomalies.

</td>
</tr>
</table>

---

## 🧠 AI 匹配引擎详解 | AI Matching Engine Deep Dive

### 架构概览 | Architecture Overview

```mermaid
graph LR
    A[📝 简历 Resume] -->|脱敏 Desensitize| B[🔒 脱敏简历 Masked]
    C[📋 职位 JobPosting] --> B
    B --> D[🤖 LangGraph4j 工作流 Workflow]
    D --> E[📊 匹配结果 MatchResult]
    E -->|SSE 推送 Push| F[💻 前端 Frontend]
    E -->|通知 Notification| G[🔔 用户 User]
```

### 四节点工作流 | Four-Node Workflow

```mermaid
flowchart TD
    Start([START]) --> RuleMatch[🔍 rule_match<br/>规则匹配<br/>Skill 40% + Experience 30% + Education 10%]
    RuleMatch --> AIAnalysis[🧠 ai_analysis<br/>AI 分析<br/>LLM 评估匹配度]
    AIAnalysis --> RiskAnalysis[⚠️ risk_analysis<br/>风险分析<br/>强制输出劣势与风险]
    RiskAnalysis --> ScoreAgg[📊 score_aggregation<br/>分数聚合<br/>综合评分与等级]
    ScoreAgg --> End([END])

    style RuleMatch fill:#4A90D9,stroke:#2E5A8C,color:#fff
    style AIAnalysis fill:#9B59B6,stroke:#7D3C98,color:#fff
    style RiskAnalysis fill:#E74C3C,stroke:#C0392B,color:#fff
    style ScoreAgg fill:#27AE60,stroke:#1E8449,color:#fff
```

### 评分权重与等级 | Scoring Weights & Levels

| 维度 Dimension | 权重 Weight | 说明 Description |
|:---:|:---:|:---|
| 技能匹配 Skill Match | 40% | 简历技能与职位要求的交集比例 Intersection ratio of resume skills and job requirements |
| 经验匹配 Experience Match | 30% | 工作年限与职位要求的匹配度 Years of experience vs. job requirements |
| 学历匹配 Education Match | 10% | 学历等级对比 Education level comparison |
| AI 分析 AI Analysis | 20% | 大语言模型综合评估 LLM comprehensive evaluation |

**匹配等级 Matching Levels：**
- 🟢 **85-100** — HIGHLY_MATCHED 高度匹配
- 🟡 **70-84** — MATCHED 匹配
- 🟠 **50-69** — PARTIALLY_MATCHED 部分匹配
- 🔴 **0-49** — NOT_MATCHED 不匹配

### AI 幻觉对抗机制 | Hallucination Resistance Mechanism

传统 AI 评估常因模型"奉承倾向"而评分虚高。我们在工作流中引入 **独立风险分析节点**：

Traditional AI evaluations often inflate scores due to model "sycophancy". We introduce an **independent risk analysis node** in the workflow:

**求职者 AI 强制输出 | Seeker AI Mandatory Output：**
```
1. 匹配优势分析（为什么这个岗位适合）
   Matching advantages (why this job fits)
2. 风险与劣势分析（为什么可能不适合）
   Risks & weaknesses (why it might not fit)
   - 技能差距风险 Skill gap risk
   - 薪资竞争力风险 Salary competitiveness risk
   - 岗位稳定性风险 Job stability risk
3. 匹配评分（0-100，风险必须扣分）
   Match score (0-100, risks MUST deduct points)
```

**招聘方 AI 强制输出 | Recruiter AI Mandatory Output：**
```
1. 候选人优势分析 Candidate advantages
2. 风险与劣势分析 Risks & weaknesses
   - 技能深度风险 Skill depth risk
   - 经验真实性风险 Experience authenticity risk
   - 稳定性风险 Stability risk (job-hopping frequency)
3. 匹配评分（0-100，风险问题必须扣分）
   Match score (0-100, risk issues MUST deduct points)
```

### 数据脱敏流程 | Data Desensitization Flow

```mermaid
sequenceDiagram
    participant S as 求职者 Seeker
    participant A as AI工作流 AI Workflow
    participant R as 招聘方 Recruiter

    S->>A: 上传简历 Upload Resume<br/>(张三丰 / 13812345678)
    Note over A: 自动脱敏 Auto-desensitize<br/>张* / 138****5678
    A->>R: 展示脱敏信息 Show Masked Info
    Note over R: 初筛阶段 Screening Phase<br/>仅看脱敏数据 Masked data only
    R->>A: 确认面试 Confirm Interview
    Note over A: 解除脱敏 Unmask<br/>显示完整信息 Show full info
    A->>R: 展示完整简历 Show Full Resume
```

---

## 🏗️ 技术架构 | Tech Stack

### 后端 | Backend

| 技术 Technology | 版本 Version | 用途 Purpose |
|:---|:---:|:---|
| Spring Boot | 3.5.14 | 后端框架 Backend framework |
| Spring Security + JWT | — | 无状态认证 Stateless authentication |
| Spring Data JPA | — | 数据访问 Data access |
| MySQL | 8.x | 关系数据库 Relational database |
| LangGraph4j | 1.6.0-rc2 | AI 工作流引擎 AI workflow engine |
| LangChain4j | 0.36.2 | 大模型调用 LLM invocation |
| DashScope (通义千问) | — | 阿里云大模型 Aliyun LLM |
| Undertow | — | NIO 容器（替代 Tomcat）NIO container (replaces Tomcat) |
| Apache Tika | 2.9.2 | 文档文本提取 Document text extraction |

### 前端 | Frontend

| 技术 Technology | 版本 Version | 用途 Purpose |
|:---|:---:|:---|
| Vue | 3.5.13 | 前端框架 Frontend framework |
| TypeScript | ~5.7.0 | 类型安全 Type safety |
| Vite | 6.2.0 | 构建工具 Build tool |
| Vue Router | 4.5.0 | 路由管理 Routing |
| Pinia | 2.3.0 | 状态管理 State management |
| Axios | 1.7.9 | HTTP 客户端 HTTP client |

---

## 📁 项目结构 | Project Structure

```
atoa/
├── atoa/                          # 后端 Backend (Spring Boot)
│   ├── src/main/java/org/example/atoa/
│   │   ├── AtoaApplication.java   # 应用入口 Application entry
│   │   ├── common/                # 通用工具 Utilities (Result, BusinessException)
│   │   ├── config/                # 配置类 Configuration (Security, JWT, Async, AI)
│   │   ├── controller/            # REST 控制器 REST controllers
│   │   ├── matchengine/           # 🤖 AI 匹配引擎 AI matching engine
│   │   │   ├── MatchWorkflow.java # LangGraph4j 工作流定义 Workflow definition
│   │   │   ├── MatchState.java    # 工作流状态 State definition
│   │   │   ├── SkillMatcher.java  # 技能匹配器 Skill matcher
│   │   │   ├── ExperienceMatcher.java # 经验匹配器 Experience matcher
│   │   │   ├── EducationMatcher.java  # 学历匹配器 Education matcher
│   │   │   └── PromptTemplate.java    # AI Prompt 模板 Prompt templates
│   │   ├── model/                 # 数据模型 Data models
│   │   │   ├── entity/            # JPA 实体 JPA entities
│   │   │   └── enums/             # 枚举类 Enums
│   │   ├── repository/            # 数据访问层 Data access layer
│   │   ├── security/              # JWT 认证 JWT authentication
│   │   ├── service/               # 业务服务层 Business services
│   │   ├── sse/                   # 📡 SSE 实时推送 SSE real-time push
│   │   └── util/                  # 工具类 Utilities
│   └── src/main/resources/
│       ├── application.yml        # 主配置 Main configuration
│       └── application-prod.yml   # 生产配置 Production configuration
│
├── atoa-frontend/                 # 前端 Frontend (Vue 3)
│   ├── src/
│   │   ├── api/                   # API 接口 API interfaces
│   │   ├── components/            # 公共组件 Components
│   │   ├── router/                # 路由配置 Router config
│   │   ├── stores/                # Pinia 状态管理 State management
│   │   ├── types/                 # TypeScript 类型 TypeScript types
│   │   ├── utils/                 # 工具函数 Utilities
│   │   └── views/                 # 页面视图 Views
│   │       ├── auth/              # 认证页面 Auth pages
│   │       ├── seeker/            # 👤 求职者端 Seeker portal
│   │       └── recruiter/         # 🏢 招聘方端 Recruiter portal
│   └── package.json
│
└── README.md
```

---

## 🚀 快速开始 | Quick Start

### 环境要求 | Prerequisites

- **Java** 17+
- **Node.js** 18+
- **MySQL** 8.x
- **Maven** 3.8+ (或使用项目自带的 `./mvnw`)

### 1. 克隆项目 | Clone

```bash
git clone https://github.com/yourusername/atoa.git
cd atoa
```

### 2. 配置数据库 | Database Configuration

创建 MySQL 数据库：
```sql
CREATE DATABASE atoa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

修改 `atoa/src/main/resources/application.yml`：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/atoa?useSSL=false&serverTimezone=Asia/Shanghai
    username: your_username
    password: your_password
```

### 3. 配置 AI 模型 | AI Model Configuration

在 `application.yml` 中配置阿里云 DashScope API Key：
```yaml
dashscope:
  api-key: your-dashscope-api-key
```

### 4. 启动后端 | Start Backend

```bash
cd atoa
./mvnw spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动。

### 5. 启动前端 | Start Frontend

```bash
cd atoa-frontend
npm install
npm run dev
```

前端开发服务器将在 `http://localhost:5173` 启动。

---

## 📡 核心 API 概览 | Core API Overview

### 认证 | Authentication

| 方法 Method | 路径 Path | 说明 Description |
|:---|:---|:---|
| POST | `/api/auth/register` | 用户注册（选择角色 SEEKER/RECRUITER）User registration |
| POST | `/api/auth/login` | 用户登录 User login |
| POST | `/api/auth/refresh` | 刷新访问令牌 Refresh access token |
| GET | `/api/auth/me` | 获取当前用户信息 Get current user |

### 简历管理（求职者）| Resume Management (Seeker)

| 方法 Method | 路径 Path | 说明 Description |
|:---|:---|:---|
| POST | `/api/resumes` | 创建简历 Create resume |
| POST | `/api/resumes/parse` | AI 解析简历文本 AI parse resume text |
| GET | `/api/resumes/my` | 查询我的简历 List my resumes |
| PUT | `/api/resumes/{id}/ai-toggle` | 切换 AI 匹配开关 Toggle AI matching |

### 职位管理（招聘方）| Job Management (Recruiter)

| 方法 Method | 路径 Path | 说明 Description |
|:---|:---|:---|
| POST | `/api/job-postings` | 创建职位 Create job posting |
| GET | `/api/job-postings/open` | 查询开放职位（公开）List open jobs (public) |
| PUT | `/api/job-postings/{id}/ai-toggle` | 切换 AI 筛选开关 Toggle AI screening |

### AI 匹配 | AI Matching

| 方法 Method | 路径 Path | 说明 Description |
|:---|:---|:---|
| POST | `/api/matches/start` | 发起 AI 匹配 Start AI matching |
| GET | `/api/matches/{id}` | 查询匹配结果 Get match result |
| POST | `/api/matches/{id}/seeker-decide` | 求职者决策 Seeker decision |
| POST | `/api/matches/{id}/recruiter-decide` | 招聘方决策（通过=解除脱敏）Recruiter decision (pass=unmask) |

### 实时通信 | Real-time Communication

| 方法 Method | 路径 Path | 说明 Description |
|:---|:---|:---|
| GET | `/api/sse/subscribe` | 建立 SSE 长连接（需认证）Establish SSE connection |

---

## 🎯 核心业务流程 | Core Business Flow

### AI 匹配完整流程 | Complete AI Matching Flow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────────────────────┐
│  求职者      │     │  招聘方      │     │         AI 匹配引擎           │
│  Seeker     │     │  Recruiter  │     │      AI Matching Engine      │
└──────┬──────┘     └──────┬──────┘     └───────────────┬─────────────┘
       │                   │                             │
       │ 创建简历 + 开启AI   │                             │
       │ Create resume     │                             │
       │──────────────────>│                             │
       │                   │ 发布职位 + 开启AI             │
       │                   │ Post job + enable AI        │
       │                   │────────────────────────────>│
       │                   │                             │
       │                   │         发起匹配            │
       │                   │         Start match         │
       │                   │────────────────────────────>│
       │                   │                             │
       │                   │              │ 1. rule_match: 规则评分
       │                   │              │ 2. ai_analysis: AI 分析
       │                   │              │ 3. risk_analysis: 风险分析 ⚠️
       │                   │              │ 4. score_aggregation: 分数聚合
       │                   │                             │
       │    SSE 推送进度    │    SSE 推送进度             │
       │    SSE progress   │    SSE progress            │
       │<──────────────────│<────────────────────────────│
       │                   │                             │
       │ 查看匹配结果       │ 查看脱敏候选人              │
       │ View result       │ View masked candidate       │
       │<──────────────────│<────────────────────────────│
       │                   │                             │
       │ 决策：投递/拒绝    │ 决策：通过/拒绝             │
       │ Decide: apply/pass│ Decide: pass/reject         │
       │──────────────────>│────────────────────────────>│
       │                   │                             │
       │                   │ 通过 → 解除脱敏 ✅          │
       │                   │ Pass → Unmask               │
       │                   │────────────────────────────>│
       │                   │                             │
```

---

## 🔮 未来展望 | Future Vision

- **🌐 A2A 协议对接** — 对接 Google A2A (Agent-to-Agent) 开放协议，实现跨平台 AI Agent 互操作
  <br>*Integrate with Google A2A protocol for cross-platform AI Agent interoperability*

- **🧠 个性化数字分身** — 基于历史行为持续学习，让每个 AI Agent 更懂其代表的人类
  <br>*Continuous learning from historical behavior to make each AI Agent better understand its human*

- **💬 多轮对话协商** — 双方 AI 就薪资、福利、入职时间等细节进行多轮谈判
  <br>*Multi-round negotiation on salary, benefits, start date, etc.*

- **📊 招聘市场洞察** — 聚合匹配数据，生成行业薪资趋势、技能热度等分析报告
  <br>*Aggregate matching data to generate industry salary trends and skill demand reports*

---

---

<div align="center">

<!-- 底部徽章 -->
<img src="https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square" alt="License">
<img src="https://img.shields.io/badge/Made%20with-%E2%9D%A4-red.svg?style=flat-square" alt="Made with love">

<br><br>

<p><strong>ATOA</strong> — 让 AI 分身为你工作，把时间还给生活</p>
<p><em>Let AI twins work for you, give time back to life</em></p>

<br>

<sub>🎭 受 <a href="https://secondme.io">SecondMe</a> 数字分身理念启发 | Inspired by <a href="https://secondme.io">SecondMe</a> Digital Twin Concept</sub>

</div>
