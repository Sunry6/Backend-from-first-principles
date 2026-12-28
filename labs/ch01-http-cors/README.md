# 第 1 章：不依赖框架的 HTTP / CORS 实验

前置条件：JDK 27、Python 3、curl 和现代浏览器。从仓库根目录执行下列命令；每个常驻服务使用独立终端，结束后按 Ctrl+C。
**教学假设**：单号、状态和险种都是合成数据；实验固定返回同一单号，不解析业务字段，也不实现幂等、认证或持久化，不能用于生产。

## 先观察没有 CORS 的情况

```bash
java labs/ch01-http-cors/CorsDemoServer.java
```

另一个终端启动页面：

```bash
python3 -m http.server 5173 --bind localhost --directory labs/ch01-http-cors
```

打开 <http://localhost:5173>，再打开 DevTools → Network。API 默认端口为 8080，请勿同时启动同端口的主项目。

```bash
curl -i -X POST http://localhost:8080/api/v1/applications \
  -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-001' \
  -d '{"planCode":"HEALTH_BASIC","sumInsured":"10000.00"}'
curl -i -X OPTIONS http://localhost:8080/api/v1/applications \
  -H 'Origin: http://localhost:5173' \
  -H 'Access-Control-Request-Method: POST' \
  -H 'Access-Control-Request-Headers: Content-Type, Idempotency-Key'
```

| 操作 | 预期观察 | 原因 |
| --- | --- | --- |
| curl POST | 201 与 `{"applicationNo":"APP-LAB-001","status":"DRAFT"}` | curl 不执行浏览器 CORS 检查。 |
| curl OPTIONS | 204，但没有 `Access-Control-Allow-Origin` | HTTP 请求成功不等于浏览器获得跨域许可。 |
| 页面 JSON 按钮 | OPTIONS 失败，实际 POST 没发出，页面显示 fetch 错误 | JSON 和 `Idempotency-Key` 触发预检。 |
| 页面 text/plain 按钮 | 不发 OPTIONS；POST 已执行并返回 201，但页面读不到响应 | 简单请求先发送，再由浏览器检查响应是否可读。 |

## 启用 CORS 再对照

在 API 终端按 Ctrl+C，然后执行：

```bash
java labs/ch01-http-cors/CorsDemoServer.java --cors
```

再次点击两个按钮：JSON 请求先收到 204 预检许可，再 POST 得到 201；简单请求直接 POST，页面均可读到合成 JSON。
许可仅给 `http://localhost:5173`，允许 `POST, OPTIONS` 与 `Content-Type, Idempotency-Key`，预检最大缓存时间为 600 秒（浏览器可设置更小上限）。
预检缓存有效时再次点击可能看不到 OPTIONS，可清理站点数据或换浏览器隐私窗口重试。
其他来源收不到允许源头；不代表服务端认证或阻止了简单请求，服务端仍须另做鉴权。

所有响应带 `X-Content-Type-Options: nosniff`，代码展示先设置头，再调用 `sendResponseHeaders`。其他方法返回 405 与 `Allow: POST, OPTIONS`。

```bash
curl -i http://localhost:8080/api/v1/applications
java labs/ch01-http-cors/CorsDemoServer.java --cors --port 18081
```

自定义端口时修改页面的 API 地址；`--port 0` 由系统分配端口，实际端口打印在终端。服务仅绑定 localhost。
本实验虚拟线程只为简化机制演示；生产需限制并发、请求体大小、执行时限并正确处理持久化与幂等。

## 理解检查

1. 没有 CORS 许可时，为什么简单 POST 仍可改变服务端状态？
2. 为什么不能拿 CORS 代替认证、授权与 CSRF 防护？
3. 为什么不能在 `sendResponseHeaders` 之后补安全头？

浏览器行为依据：[MDN CORS](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CORS)。
