package com.mycompany.app;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AppTest {
    @Test
    public void testAppMessage() {
        App app = new App();
        assertEquals("DevOps Graduate Project", app.getMessage());
    }

    @Test
    public void healthEndpointReturnsOk() throws Exception {
        HttpServer server = App.startServer(0);
        try {
            int port = server.getAddress().getPort();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/health"))
                    .build();
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("\"status\":\"UP\""));
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void metricsEndpointIsPrometheusCompatible() throws Exception {
        HttpServer server = App.startServer(0);
        try {
            int port = server.getAddress().getPort();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/metrics"))
                    .build();
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("devops_app_up 1"));
        } finally {
            server.stop(0);
        }
    }
}
