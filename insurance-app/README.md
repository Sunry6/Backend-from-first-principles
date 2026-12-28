# 保险录单学习工程：第 1 章学生练习

**教学假设**：险种 `HEALTH_BASIC`、申请人 `SYNTHETIC-001`、CNY 保额最低 10000.00、状态枚举与日期均为教学示例，不代表公司的实际核保规则；禁止录入真实个人资料。
环境为 JDK 27 与 Maven 3.10.3，固定 Spring Boot 4.2.1。依赖直接从 Maven Central 解析，不降级到 Boot 3.x。

## 运行与 Red → Green

从仓库根目录进入工程：

```bash
cd insurance-app
mvn test-compile
mvn -Dtest=ScaffoldSmokeTest test
mvn -Dtest=Chapter01HttpAndCorsAcceptanceTest test
mvn test
mvn spring-boot:run
```

前两条 Maven 命令应成功：上下文与 UTC Clock 就绪，Money 的精度和非法值检查通过。
Chapter 1 验收测试带 `student-exercise` 标签，**默认包含在 `mvn test` 中，尚未完成时退出码为 1 是预期结果**，不要禁用或改断言来伪装 Green。
初始状态：格式错误 JSON 和两项 Bean Validation 测试通过；提交 / 幂等、安全头和两项 CORS 测试失败。实测本章验收为 11 项中 3 项通过、8 项预期断言失败、0 项执行错误。
没有 CORS 映射时，当前 MVC 对恶意源 OPTIONS 返回 200 但不附允许源头；补完白名单映射后，恶意源才按验收要求返回 403。
用例暂时返回 null，Controller 明确返回 501，避免因空指针或 Spring 装配错误制造假 Red。实现用例后该占位分支不会进入。

启动后接口为 `http://localhost:8080/api/v1/applications`；本工程与 JDK 实验默认端口相同，不同时启动。
新建成功应为 201、带 `Location`；同键同参重放应为 200、返回相同单号；同键异参应为 409；缺键应为 400。
格式错误返回 400，合法 JSON 的字段校验失败返回 422，错误体为 RFC 9457 `ProblemDetail`，不包含被拒绝原值和堆栈。
`Location` 本章仅声明创建的资源标识，GET 详情接口留给后续章节。

## 你只需要完成三个文件

路径均相对于 `src/main/java/com/insure/learning/insurance/`：

| 文件 | 任务 | 如何验收 |
| --- | --- | --- |
| `application/SubmitPolicyApplicationUseCase.java` | 按中文步骤处理缺键、规范化摘要、重放 / 冲突、构造领域对象与保存；使用注入的 Clock。 | 创建、缺键、重放、冲突测试由 Red 变 Green。 |
| `api/SecurityHeadersFilter.java` | 在放行请求前设置四个安全 / 缓存头，错误响应也须覆盖。 | `errorsAlsoHaveSecurityHeaders` 通过。 |
| `api/CorsConfig.java` | 精确允许本地页面源、指定方法与头，预检缓存 86400 秒。 | 允许源通过，恶意源仍被拒绝。 |

可通过 `rg 'TODO\(student\)' src/main/java` 找到入口。Controller、错误转换、存储和时间配置已经接好，不需要填模板样板代码。
建议依次实现提交用例、安全头、CORS；每完成一块，重跑对应验收用例，最后执行 `mvn test`。

## 模型与边界

- API 使用不可变 record、BigDecimal 和 LocalDate；入口注解与领域构造器分别检查结构及业务不变量。
- Money 明确采用 scale=2、HALF_UP；输入超过两位小数直接拒绝，不悄悄舍入保额。小数不足两位补零；不支持所有币种的小数位规则。
- `effectiveDate` 是按 Asia/Shanghai 解释的业务日期；`createdAt` 是 UTC Instant。验收中使用固定 Clock，避免系统时间影响结果。
- 单 JVM 的 synchronized 用例边界可用于本阶段演示串行防重；ConcurrentHashMap 本身无法让“查键 → 创建 → 登记”跨 Map 原子提交。
- 内存数据重启即丢失，没有跨实例一致性。本章没有生产级鉴权、DB、Redis 或真实支付。
- Stage 2 必须改成 PolarDB PG 唯一约束 + 同事务登记与落库；远程调用不能放进数据库事务，有可靠通知需求时使用 Outbox。
- 当前验收覆盖顺序重放，不能证明多实例并发或崩溃恢复正确；后续必须补真实 DB 集成与并发测试。

## Spring Boot 4.2 与 3.x 的实际区别

| 方面 | 本工程 Boot 4.2.1 | Boot 3.x 对照 |
| --- | --- | --- |
| Web 依赖 | 使用模块化 `spring-boot-starter-webmvc`。 | 常用 `spring-boot-starter-web`；不能只按旧 starter 列表搬运。 |
| MockMvc 依赖 | `spring-boot-starter-webmvc-test` 包含通用测试支持和 MVC 测试模块。 | 常用 `spring-boot-starter-test`。 |
| MockMvc 注解 | `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`。 | `org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc`。 |
| JSON | 默认 Jackson 3，核心包为 `tools.jackson`；本工程通过 MVC 序列化，不手动 new ObjectMapper。 | 默认 Jackson 2，核心包为 `com.fasterxml.jackson`；Jackson 注解包不全部随之改名。 |
| 422 枚举 | 使用 Framework 7 的 `HttpStatus.UNPROCESSABLE_CONTENT`。 | 常见名称为 `UNPROCESSABLE_ENTITY`；两者数字均为 422。 |
| ProblemDetail | 配置键仍为 `spring.mvc.problemdetails.enabled=true`。 | 配置键相同；自定义 Advice 负责本项目的字段错误语义。 |

官方依据：[Boot 测试文档](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html)、[Boot 4 迁移指南](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)、[Spring 错误响应](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)。

## 理解检查

1. 合法 JSON 中保额过低为什么不同于 JSON 少了右括号？
2. 同键同参为什么返回已有单号，而不能重新生成一个 APP 编号？
3. 过滤器在响应提交后才写安全头，浏览器还能看见吗？
4. synchronized 能保证多个服务实例之间的幂等吗？为什么 Stage 2 仍需要数据库约束？
