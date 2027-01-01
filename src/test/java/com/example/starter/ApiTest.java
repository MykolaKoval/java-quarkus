package com.example.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ApiTest {

    @TestHTTPResource("/")
    URI baseUri;

    @Test
    void rootReturnsHello() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Hello from java-quarkus"));
    }

    @Test
    void healthReturnsOk() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/health");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"ok\""));
        assertTrue(response.body().contains("\"uptime\":"));
    }

    @Test
    void openApiDescribesEndpoints() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/q/openapi");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("/health:"));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(baseUri.resolve(path)).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
