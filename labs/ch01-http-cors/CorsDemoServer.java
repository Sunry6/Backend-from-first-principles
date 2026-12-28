import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/** 教学假设：产品、单号和 DRAFT 状态均为合成数据；本实验不实现持久化或幂等。 */
public class CorsDemoServer {
    public static void main(String[] args) throws Exception {
        boolean cors = false;
        int port = 8080;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--cors" -> cors = true;
                case "--port" -> {
                    if (++i >= args.length) throw new IllegalArgumentException("--port 需要端口号");
                    port = Integer.parseInt(args[i]);
                }
                default -> throw new IllegalArgumentException("未知参数：" + args[i]);
            }
        }
        final boolean corsEnabled = cors;
        var executor = Executors.newVirtualThreadPerTaskExecutor();
        var server = HttpServer.create(new InetSocketAddress("localhost", port), 0);
        server.setExecutor(executor);
        server.createContext("/api/v1/applications", exchange -> {
            try (exchange) {
                var headers = exchange.getResponseHeaders();
                // 必须先设置头，再 sendResponseHeaders；提交后再设置不会发给客户端。
                headers.set("X-Content-Type-Options", "nosniff");
                headers.set("Cache-Control", "no-store");
                headers.set("Allow", "POST, OPTIONS");
                if (!exchange.getRequestURI().getPath().equals("/api/v1/applications")) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                if (corsEnabled) {
                    headers.set("Vary", "Origin");
                    if ("http://localhost:5173".equals(exchange.getRequestHeaders().getFirst("Origin"))) {
                        headers.set("Access-Control-Allow-Origin", "http://localhost:5173");
                        headers.set("Access-Control-Allow-Methods", "POST, OPTIONS");
                        headers.set("Access-Control-Allow-Headers", "Content-Type, Idempotency-Key");
                        headers.set("Access-Control-Max-Age", "600");
                    }
                }
                if ("OPTIONS".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(204, -1);
                } else if ("POST".equals(exchange.getRequestMethod())) {
                    // 实验只观察协议；不解析请求体，不代表真实录单接口。
                    byte[] body = "{\"applicationNo\":\"APP-LAB-001\",\"status\":\"DRAFT\"}"
                            .getBytes(StandardCharsets.UTF_8);
                    headers.set("Content-Type", "application/json; charset=utf-8");
                    exchange.sendResponseHeaders(201, body.length);
                    exchange.getResponseBody().write(body);
                } else {
                    exchange.sendResponseHeaders(405, -1);
                }
            }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            executor.close();
        }));
        server.start();
        System.out.printf("Listening http://localhost:%d cors=%s%n", server.getAddress().getPort(), corsEnabled);
    }
}
