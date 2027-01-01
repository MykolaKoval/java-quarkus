package com.example.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    void timestampReturnsCurrentDateTime() throws IOException, InterruptedException {
        Instant before = Instant.now();
        HttpResponse<String> response = get("/timestamp");
        Instant after = Instant.now();

        assertEquals(200, response.statusCode());
        Matcher matcher = Pattern.compile("\\{\"timestamp\":\"([^\"]+)\"}").matcher(response.body());
        assertTrue(matcher.matches(), response.body());
        Instant timestamp = Instant.parse(matcher.group(1));
        assertFalse(timestamp.isBefore(before));
        assertFalse(timestamp.isAfter(after));
    }

    @Test
    void openApiDescribesEndpoints() throws IOException, InterruptedException {
        HttpResponse<String> response = get("/q/openapi");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("/health:"));
        assertTrue(response.body().contains("/timestamp:"));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(baseUri.resolve(path)).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
