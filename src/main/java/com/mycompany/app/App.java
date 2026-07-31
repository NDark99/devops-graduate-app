package com.mycompany.app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class App {

    private static final String MESSAGE = "DevOps Graduate Project";
    private static final String HOME_PAGE = loadResource("/index.html");
    private static final AtomicLong REQUESTS = new AtomicLong();

    public App() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = startServer(port);
        System.out.printf("%s listening on port %d%n", MESSAGE, server.getAddress().getPort());
    }

    public static HttpServer startServer(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", App::handleHome);
        server.createContext("/api/info", App::handleInfo);
        server.createContext("/health", App::handleHealth);
        server.createContext("/metrics", App::handleMetrics);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server;
    }

    private static void handleHome(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        if (!"/".equals(exchange.getRequestURI().getPath())) {
            respond(exchange, 404, "application/json; charset=utf-8", "{\"error\":\"Not found\"}\n");
            return;
        }

        String version = System.getenv().getOrDefault("APP_VERSION", "development");
        String body = HOME_PAGE
                .replace("{{APPLICATION_NAME}}", escapeHtml(MESSAGE))
                .replace("{{APPLICATION_VERSION}}", escapeHtml(version));
        respond(exchange, 200, "text/html; charset=utf-8", body);
    }

    private static void handleInfo(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        String version = System.getenv().getOrDefault("APP_VERSION", "development");
        String body = """
                {"application":"%s","version":"%s","timestamp":"%s"}
                """.formatted(MESSAGE, version, Instant.now());
        respond(exchange, 200, "application/json; charset=utf-8", body);
    }

    private static void handleHealth(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        respond(exchange, 200, "application/json; charset=utf-8", "{\"status\":\"UP\"}\n");
    }

    private static void handleMetrics(HttpExchange exchange) throws IOException {
        REQUESTS.incrementAndGet();
        String body = """
                # HELP devops_app_up Whether the application is running.
                # TYPE devops_app_up gauge
                devops_app_up 1
                # HELP devops_app_http_requests_total Total HTTP requests handled.
                # TYPE devops_app_http_requests_total counter
                devops_app_http_requests_total %d
                """.formatted(REQUESTS.get());
        respond(exchange, 200, "text/plain; version=0.0.4; charset=utf-8", body);
    }

    private static void respond(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        }
        System.out.printf("%s %s %d%n", exchange.getRequestMethod(), exchange.getRequestURI(), status);
    }

    private static String loadResource(String path) {
        try (InputStream input = App.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Missing classpath resource: " + path);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read classpath resource: " + path, exception);
        }
    }

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public String getMessage() {
        return MESSAGE;
    }
}
