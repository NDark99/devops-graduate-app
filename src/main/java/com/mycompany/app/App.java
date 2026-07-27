package com.mycompany.app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class App {

    private static final String MESSAGE = "DevOps Graduate Project";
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
        server.createContext("/health", App::handleHealth);
        server.createContext("/metrics", App::handleMetrics);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server;
    }

    private static void handleHome(HttpExchange exchange) throws IOException {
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

    public String getMessage() {
        return MESSAGE;
    }
}
