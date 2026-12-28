# ROADMAP — 保险金融后端学习路线图（Backend from First Principles → 生产实战）

本路线图基于双方已确认的学习目标、技术基线与互动方式制定，配合 [AGENTS.md](./AGENTS.md) 共同约束整个学习仓库的演进节奏。

---

## 1. 已确认的核心决策

| 维度 | 最终约定 |
| --- | --- |
| **学习目标** | 从底层机制出发，系统掌握胜任公司 **保险金融（核保 Underwriting / 录单 Policy Entry）** 后端开发的能力。 |
| **目标技术栈** | **Java 27** + **Spring Boot 4.2.1** + **Maven 3.10.3** + **微服务** + **Redis** + **PolarDB（PostgreSQL 兼容版）**；关键版本差异处附 **Spring Boot 3.x / Java 17–21** 对照说明。 |
| **项目形态（双轨并行）** | ① **`labs/`（极简机制实验）**：每章先用最少依赖的小实验亲眼验证底层机制；<br>② **`insurance-app/`（贯穿实战主项目）**：从单体录单服务一路演进到「录单 + 核保」双微服务的迷你保险系统，每章往里叠加一层生产能力。 |
| **日常互动节奏** | **Gemini 主笔中文精校**（Codex 交叉核验 + `autocorrect` 排版校验） → **你通读并过理解检查题** → **Codex 搭好工程骨架与验收测试（Red）** → **你亲手实现核心业务逻辑把测试跑绿（Green）** → **Gemini 逐行 Review 并复盘**。 |
| **精校翻译与公开笔记** | 紧跟主线阶段，每次提前 **1–2 章** 备好完整本地中文精校稿于 `docs/chapters/`（按版权边界已加入 `.gitignore`，仅留本地）；同时在 `docs/notes/` 沉淀 100% 原创的结构化学习笔记与官方校注推送到公开库，术语统一维护于 [glossary/terminology.csv](./glossary/terminology.csv)。 |

> **【教学假设】声明**：实战主项目 `insurance-app` 中的投保单字段、险种代码、费率公式、状态流转（如 `Draft → Validated → Auto-Underwriting → Manual-Underwriting / Pending-Payment → Issued / Declined / Withdrawn`）与角色权限均为教学假设，不代表公司真实生产规则。

---

## 2. 仓库目录规划

```text
Backend-from-first-principles/
├── AGENTS.md                  # 工程规范、技术栈最佳实践与多 Agent 协作契约
├── ROADMAP.md                 # 本文件：阶段路线与实时进度追踪
├── glossary/
│   └── terminology.csv        # 全仓中英文统一术语表
├── docs/
│   ├── notes/                 # 100% 原创结构化学习笔记、官方校注与保险场景对照（公开入库）
│   └── chapters/              # 本地个人学习中文精校稿（按版权边界 gitignore，仅留本地）
├── labs/
│   └── ch01-http-cors/        # 每章独立极简实验（先机制、后框架）
└── insurance-app/             # 贯穿主项目：迷你保险录单与核保系统（Java 27 + Spring Boot 4.2.1）
```

---

## 3. 四阶段主线规划（+ 选修池）

### Stage 1：请求如何规范、安全地进来（单体录单入口成型）

- **主线章节顺序**：
  1. **01 HTTP & CORS**（`01-http-and-cors`）— 已完成精校与核验；建立 HTTP 报文、方法语义、幂等键、CORS 预检、状态码与安全头直觉。
  2. **02 路由**（`02-routing-in-backend`）+ **03 序列化与反序列化**（`03-serialization-and-deserialization`）— 理解请求匹配、JSON 映射（含 `BigDecimal` 与 `java.time` 序列化陷阱）。
  3. **05 校验与转换**（`05-validations-and-transformations`）+ **06 分层与中间件**（`06-controllers-services-and-middlewares`）— 建立 `api → application → domain → infrastructure` 依赖反转、Filter/Interceptor 与 Jakarta Validation + 领域不变量双重校验。
  4. **07 REST API 设计**（`07-api-design-rest`）— 穿插 **22 自动化测试** 的 JUnit 5 / MockMvc 入门，规范资源建模、分页、幂等与 RFC 9457 `ProblemDetail` 统一错误体。
  5. **04 认证与授权**（`04-authentication-and-authorization`）+ **17 后端安全**（`17-backend-security`）— Spring Security + CORS 过滤器顺序、JWT 吊销与短效策略、防越权（IDOR）、防批量赋值与 PII 脱敏。
- **阶段里程碑（`insurance-app` v1）**：
  - 具备规范的分层结构、不可变 `record` DTO、`Money`/`Rate` 值对象、显式状态机雏形、安全头、CORS 与防越权单元测试/MockMvc 验收测试。

### Stage 2：数据如何绝对不出错（PolarDB PG + Redis 核心硬实力）

- **主线章节顺序**：
  1. **08 数据库**（`08-databases`）— 深度拓展 **PolarDB（PostgreSQL 兼容版）**：Flyway 迁移、`NUMERIC`/`TIMESTAMPTZ` 类型、唯一/检查约束、MVCC 与隔离级别、乐观锁（`version`）vs `SELECT ... FOR UPDATE`、`EXPLAIN (ANALYZE, BUFFERS)`、部分索引，以及 **PolarProxy 读写分离的会话一致性 vs 全局一致性**。
  2. **09 缓存**（`09-caching`）— 深度拓展 **Redis**：Cache-Aside、穿透/击穿/雪崩防护、键命名与 TTL 抖动、分布式锁（租约 + owner token + Lua 原子解锁）及其不可替代数据库兜底的边界。
  3. **20 并发与并行**（`20-concurrency-and-parallelism`）— IO 密集 vs CPU 密集、Tomcat 线程与数据库连接池容量关系、Java 27 虚拟线程的正确用法与限流。
- **阶段里程碑（`insurance-app` v2）**：
  - 引入 **Testcontainers（PostgreSQL + Redis）** 真实集成与双连接并发测试，验证：录单幂等防重（同键同参重放、同键异参拒绝）、核保并发乐观锁防丢失更新（`If-Match` + 条件 `UPDATE`）、不可变审计日志、以及产品/费率缓存与分布式锁租约过期边界。

### Stage 3：跨服务与高可靠（拆为「录单 + 核保」双微服务）

- **主线章节顺序**：
  1. **12 错误处理与容错**（`12-error-handling-and-fault-tolerance`）— 超时预算、仅对幂等操作的有界指数退避 + 抖动重试、熔断/隔舱与金融降级原则（绝不把未知改成通过）。
  2. **10 后台任务队列**（`10-task-queues-and-background-jobs`）+ **23 消息队列与事件流**（`23-message-brokers-and-kafka`）— 重点落地 **Transactional Outbox（本地消息表）**、独立投递调度器与消费者按事件 ID 幂等去重。
  3. **13 微服务间通信**（`13-grpc-and-inter-service-communication`）— 同步 HTTP/gRPC 与异步事件边界、契约演进与跨服务读后写一致性处理。
  4. **14 配置管理**（`14-configuration-management`）+ **15 日志与可观测性**（`15-logging-and-observability`）+ **16 优雅停机**（`16-graceful-shutdown`）— 结构化 JSON 日志、`traceId`/MDC 透传与脱敏、liveness/readiness 探针与在途任务安全交接。
  5. **25 OpenAPI 规范**（`25-openapi-specification`）— 跨服务与前后端接口契约文档化。
- **阶段里程碑（`insurance-app` v3）**：
  - 拆分为 **Policy Entry Service（录单服务）** 与 **Underwriting Service（核保服务）**，跑通“录单事务内落库 + 写 Outbox → 事务外可靠触发核保 → 模拟下游超时、重复/乱序回调、独立连接写后读的端到端故障恢复测试”。

### Stage 4：生产交付与性能调优

- **主线章节顺序**：
  1. **18–19 扩缩容与性能工程**（`18-scaling-and-performance-part-1`、`19-scaling-and-performance-part-2`）— 瓶颈定位、慢 SQL 与索引调优、连接池与背压。
  2. **21 容器化与 CI/CD**（`21-docker-k8s-and-ci-cd`）— 多阶段 Docker 镜像构建、健康检查、最小权限运行与流水线门禁。
  3. **22 自动化测试（完整体系收口）**（`22-automated-testing`）— 梳理单元、切片、Testcontainers 集成与并发回归测试金字塔。
- **阶段里程碑（`insurance-app` v4）**：
  - 形成一套可一键构建、全量测试通过、带可观测指标与容器化交付脚本的准生产级保险后端参考工程。

### Stage 5：按需选修池（主干通关后按兴趣或业务需要挑选）

- **11 全文检索 Elasticsearch**（`11-full-text-search-elasticsearch`）— 适合后续做保单/理赔多条件检索时学习。
- **24 WebSockets 与实时通信**（`24-websockets-and-real-time`）— 对比 SSE 与双向长连接选型。
- **26 AI Agents 与循环工程**（`26-ai-agents-and-loop-engineering`）— 结合核保辅助/文档抽取场景拓展。
- **27 系统设计实战**（`27-url-shortener-system-design`）— 除精校原章外，加演一场**「保险高并发录单与核保系统设计」**结业架构评审。

---

## 4. 进度追踪表

| 阶段 | 模块 / 章节 | 精校译文 | 极简实验（`labs/`） | 主项目（`insurance-app/`） | 验收与 Review |
| --- | --- | --- | --- | --- | --- |
| Stage 1 | 01 HTTP & CORS | ✅ 原创公开笔记（[01-http-and-cors-notes.md](./docs/notes/01-http-and-cors-notes.md)）+ 本地精校稿 | ✅ 已就绪（[labs/ch01-http-cors](./labs/ch01-http-cors/README.md)） | ✅ 骨架与验收测试已就绪（[insurance-app](./insurance-app/README.md)，3 个 `TODO(student)` 待你实现） | ⏳ 待你阅读、过题并把 8 项 Red 跑绿 |
| Stage 1 | 02 路由 & 03 序列化 | ⏳ 下一批准备 | ⏳ | ⏳ | ⏳ |
| Stage 1 | 05 校验 & 06 分层 | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 1 | 07 REST API（+ 22 测试入门） | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 1 | 04 认证授权 & 17 安全 | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 2 | 08 数据库（PolarDB PG） | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 2 | 09 缓存（Redis） | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 2 | 20 并发与并行 | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 3 | 12 容错 & 10/23 异步与 Outbox | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 3 | 13 微服务通信 & 14/15/16/25 | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 4 | 18–19 性能 & 21 容器化 & 22 收口 | ⏳ | ⏳ | ⏳ | ⏳ |
| Stage 5 | 11 / 24 / 26 / 27（选修池） | ⏳ | ⏳ | ⏳ | ⏳ |
