# 第 1 章学习笔记：HTTP、CORS 与保险后端入口边界（原创）

> **说明**：本笔记为个人学习 *Backend from First Principles* 第 1 章后，结合 **RFC 9110 / 9112 / 9113、MDN、Spring Boot 4.2、PostgreSQL 16** 官方文档与 **保险金融（录单 / 核保）** 场景整理的**原创结构化总结**，不含上游原文逐段译文。完整本地精校稿仅存于个人学习环境。

---

## 1. 一张图看懂一次 HTTP 请求的完整闭环

```mermaid
flowchart LR
    C["客户端\n浏览器 / 移动端 / 上游微服务"]
    Pipe["传输与边界层\nKeep-Alive + TLS + 反向代理 / 网关"]
    subgraph App["无状态应用服务（Spring Boot 4.2）"]
        A1["1. 过滤器链：安全头 / CORS / 认证鉴权"]
        A2["2. 契约解析：反序列化 + Bean Validation"]
        A3["3. 条件与幂等守卫：Idempotency-Key / If-Match"]
        A4["4. 缓存与内容协商：Cache-Control / ETag / Accept"]
        A5["5. 执行领域用例：遵循方法语义写库与审计"]
        A1 --> A2 --> A3 --> A4 --> A5
    end
    Resp["状态码响应\n2xx / 3xx / 4xx / 5xx / 206 / SSE"]

    C --> Pipe --> A1
    A5 --> Resp --> C
```

---

## 2. 核心协议机制精炼（从请求、数据变化与失败场景理解）

### 2.1 无状态、连接演进与报文边界

- **无状态（Statelessness）的取舍**：服务端不在内存保存跨请求的会话记忆，换来的是任意节点可替换的水平扩展与崩溃恢复能力；代价是每次请求必须自包含身份凭证（Cookie 或 `Authorization: Bearer`）。
- **协议版本演进本质**：`HTTP/1.0`（每次新建 TCP）→ `HTTP/1.1`（默认持久连接 `keep-alive`、强制 `Host` 支持虚拟主机，但同一连接响应仍须按序返回，存在应用层队头阻塞，见 [RFC 9112 §9.3.2](https://www.rfc-editor.org/rfc/rfc9112.html#section-9.3.2)）→ `HTTP/2`（单连接多路复用、二进制分帧、HPACK 压缩，但仍受底层 TCP 丢包重传阻塞）→ `HTTP/3`（基于 UDP 的 QUIC，按流独立重传并缩短握手延迟）。
- **报文与写入顺序铁律**：所有 HTTP 报文都遵循「起始行 → 头部 → 空行 → 正文」；应用代码必须在提交状态码与写出响应体**之前**完成全部响应头设置，否则后续修改的响应头不会发往客户端。

### 2.2 方法语义与幂等防重（RFC 9110）

依据 [RFC 9110 §9.2](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2)，判断接口能否重试、能否缓存只看三个属性：

| 方法 | 安全（只读） | 幂等（可重试） | 可缓存 | 典型场景与注意点 |
| --- | --- | --- | --- | --- |
| `GET` / `HEAD` | 是 | 是 | 是 | 只读查询；绝不能借 `GET` 触发状态修改 |
| `PUT` | 否 | 是 | 否 | 已知完整 URL 的整份替换；重试不产生副本 |
| `DELETE` | 否 | 是 | 否 | 首次 `200`/`204`、再次 `404`，最终状态等价故幂等 |
| `POST` | 否 | 否 | 通常否 | 创建资源或触发动作；网络超时重试极易重复建单/扣款，必须引入 `Idempotency-Key` |
| `PATCH` | 否 | 不保证 | 通常否 | 局部更新；累加/追加类操作非幂等 |
| `OPTIONS` | 是 | 是 | 否 | CORS 预检探路 |

### 2.3 认证、安全头与 CORS 跨域

- **Session Cookie vs JWT**：
  - Session Cookie 由服务端（生产用共享 Redis）存状态，吊销容易，但浏览器会自动跨站携带 Cookie，需配合 `HttpOnly`（防 XSS 窃取）、`Secure`（仅 HTTPS）与 `SameSite=Strict/Lax`（防 CSRF）。
  - JWT 由 `header.payload.signature` 三段 Base64URL 组成——**编码不是加密**，任何人都能明文解码 Payload，绝不能在里面放身份证号、手机号等敏感信息；签名只保证未被篡改，吊销通常依赖短效 Access Token + Redis 黑名单或权限版本号。
- **CORS 的真实执行者是浏览器**：
  - 同源三要素为 **协议 + 主机 + 端口**；CORS 用来保护**已登录用户的浏览器会话**不被第三方恶意网页偷读，而不是保护服务端（服务端靠认证、鉴权与 CSRF 防护自保）。
  - 发送 `Content-Type: application/json`、携带 `Authorization` / `Idempotency-Key` 或使用 `PUT`/`PATCH`/`DELETE` 时，浏览器会先发 `OPTIONS` 预检请求；开启 `Access-Control-Allow-Credentials: true` 时，`Access-Control-Allow-Origin` 严禁写 `*`。
- **必备安全响应头**：`Strict-Transport-Security`（防降级）、`Content-Security-Policy`（防 XSS）、`X-Frame-Options: DENY`（防点击劫持）、`X-Content-Type-Options: nosniff`（防 MIME 嗅探）、含敏感数据接口加 `Cache-Control: no-store`。

### 2.4 状态码、重定向、缓存与并发控制

- **易混状态码分界**：
  - `401`（未登录认证）vs `403`（已登录但无权操作）；
  - `400`（报文语法损坏，无法解析）vs `422`（语法合法，但业务/字段规则校验失败）；
  - `502` / `503` / `504` 多由前端反代或网关在无法连通上游/上游超时时返回，排障先查网关与上游进程健康状态。
- **重定向保留方法**：`301`/`302` 历史上可能被客户端把 `POST` 降级为 `GET` 并丢掉请求体；需要保留方法和请求体时用 `307`/`308`，需要表单提交后防刷新重交（Post/Redirect/Get）时用 `303`。
- **HTTP 缓存两层模型**：第一层看新鲜度（`Cache-Control: max-age`、`private`/`no-store`、`immutable`），第二层做再验证（`ETag` + `If-None-Match` → 未变回 `304`）；随请求头变化的响应务必补 `Vary`（如 `Vary: Accept-Encoding`）。
- **乐观锁防丢失更新**：读时下发 `ETag`，写时要求 `If-Match`；版本冲突回 `412 Precondition Failed`，避免并发编辑静默覆盖。

### 2.5 传输优化、代理与 HTTPS

- **大文件与流式选型**：上传大文件用 `multipart/form-data`；断点续传用 `Range` + `206 Partial Content`；单向服务端实时推流优先用 SSE（`text/event-stream`），仅在需要双向低延迟高频通信时再上 WebSocket（`101 Switching Protocols`）。
- **反向代理与转发头**：反代终止 TLS 后，应用本地看到的往往是代理内网 IP 和明文 HTTP；读取 `X-Forwarded-For` / `X-Forwarded-Proto` 时**必须只信任已知受信任代理网段**，通过 Spring Boot `server.forward-headers-strategy` 安全还原，防止客户端伪造审计 IP 或拼出 `http://` 链接。

---

## 3. 工程避坑与官方源码核验清单（重点）

| 避坑点 | 生产风险 | 正确做法与官方依据 |
| --- | --- | --- |
| **幂等键仅靠内存或纯 Redis** | 并发竞态（TOCTOU）重复执行；Redis 淘汰/主从切换丢键导致重单/重扣 | 以 PolarDB PostgreSQL `(caller, scope, idempotency_key)` **`UNIQUE` 约束** + 请求摘要校验（同键异参回 `409`）+ 原子占位兜底，事务内禁调远程 RPC，必要时配 Outbox / 对账恢复（[RFC 9110 §9.2.2](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.2)）。 |
| **`If-Match` 仅在 Java 内存比较** | `READ COMMITTED` 下两请求同时读到旧版本并放行，仍发生丢失更新 | 将 `If-Match` 透传到数据库原子条件更新（`WHERE id = ? AND status = ? AND version = ?`）并强制检查影响行数（[PostgreSQL 16 隔离级别文档](https://www.postgresql.org/docs/16/transaction-iso.html#XACT-READ-COMMITTED)）。 |
| **Spring Security 拦截 CORS 预检** | `OPTIONS` 预检不带 Token，先被 Security 过滤器链拦截 | 在 `SecurityFilterChain` 启用 `.cors(Customizer.withDefaults())`，MVC 场景会自动复用已有 CORS 配置，无需强行重复建 Bean（[Spring Security MVC CORS 文档](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html#cors-mvc)）。 |
| **误以为返回 `Resource` 自动处理 `If-Range`** | 断点续传期间文件已更新，客户端可能拼出损坏文件 | 核对 [Spring Framework 6.2.13 `AbstractMessageConverterMethodProcessor.java`](https://github.com/spring-projects/spring-framework/blob/v6.2.13/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/AbstractMessageConverterMethodProcessor.java#L227) 可知该路径仅按 `Range` 返回 `206`/`416`，**不校验 `If-Range`**；需显式校验版本验证器或交由网关/对象存储处理。 |
| **HTTP/2 写入逐跳头** | 触发协议错误或被网关拒绝 | 禁止在 HTTP/2 报文发送 `Connection`/`Keep-Alive`/`Transfer-Encoding`/`Upgrade`，唯一例外为 `TE: trailers`（[RFC 9113 §8.2.2](https://www.rfc-editor.org/rfc/rfc9113.html#section-8.2.2)）。 |
| **Spring Boot 3.x vs 4.2 Tomcat 包路径变化** | 照抄旧代码编译失败 | Boot 4.0+ 移至 [`org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory`](https://docs.spring.io/spring-boot/4.0/api/java/org/springframework/boot/tomcat/servlet/TomcatServletWebServerFactory.html)，Boot 3.x 为 [`org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory`](https://docs.spring.io/spring-boot/3.5/api/java/org/springframework/boot/web/embedded/tomcat/TomcatServletWebServerFactory.html)；优先用 `application.yml` 配置超时。 |
| **SSE 使用无界线程池** | 高并发长连接打满线程导致 OOM | 禁用 `Executors.newCachedThreadPool()`（[JDK 25 `Executors`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Executors.html)），配置有界异步执行器或受限流的虚拟线程，并为 `SseEmitter` 设超时与清理回调（[Spring MVC Async](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html#mvc-ann-async-configuration)）。 |

---

## 4. 保险「录单 & 核保」场景映射（教学假设）

> **【教学假设】** 以下路径、状态与字段仅用于学习建模，不代表公司真实规则。

| 业务场景 | HTTP 协议设计 | 金融级工程底线 |
| --- | --- | --- |
| 提交投保申请 | `POST /api/v1/applications` + `Idempotency-Key` | 首次创建回 `201` + `Location`；同键同参重放回 `200` + 原单号；同键异参回 `409`；Stage 2 由 PolarDB 唯一约束兜底。 |
| 核保员并发提交核保结论 | `GET` 返回 `ETag`；`PATCH` 携带 `If-Match` | 结合数据库 `WHERE id = ? AND status = 'MANUAL_UNDERWRITING' AND version = ?`，影响行数为 `0` 回 `412`。 |
| 查询投保单详情 | `GET /api/v1/applications/{no}` + `Cache-Control: no-store` | 含敏感个人信息与健康告知，禁止共享缓存，严格做对象归属与权限校验（防 IDOR）。 |
| 前端工作台跨域调用 | CORS 白名单 + `OPTIONS` 预检缓存 | 仅精确允许可信前端源，禁用 `*` 搭配凭证，统一在过滤器层下发安全头。 |
| 上传体检报告 PDF | `multipart/form-data` + 体积上限 | 超限回 `413`，校验真实文件魔数，以有界缓冲流式转发对象存储，不将整文件载入内存。 |

---

## 5. 双轨动手实践与自测题

1. **轨道一（零依赖 JDK 27 实验）**：运行 [labs/ch01-http-cors/README.md](../../labs/ch01-http-cors/README.md)，对比无 CORS 与 `--cors` 下 `curl` 和浏览器 DevTools Network 面板的差异。
2. **轨道二（Spring Boot 4.2.1 主项目）**：按 [insurance-app/README.md](../../insurance-app/README.md) 完成 3 个 `TODO(student)` 文件，把 `Chapter01HttpAndCorsAcceptanceTest` 从 8 项 Red 全部跑成 Green。
3. **理解自测题**：
   - 为什么同一接口 `curl` 直接拿到 `201`，浏览器却可能连真正的 `POST` 都没发出去？
   - `400 Bad Request` 与 `422 Unprocessable Content` 分别对应录单接口的什么错误？
   - 为什么 `synchronized` 或单机 `ConcurrentHashMap` 不能解决多实例部署下的录单幂等防重？
   - 如果安全头过滤器把 `res.setHeader(...)` 写在 `chain.doFilter(req, res)` 之后，会发生什么？
