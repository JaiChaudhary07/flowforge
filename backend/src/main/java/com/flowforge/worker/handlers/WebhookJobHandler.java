package com.flowforge.worker.handlers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.job.Job;
import com.flowforge.worker.JobHandler;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class WebhookJobHandler implements JobHandler {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WebhookJobHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public String type() {
        return "webhook";
    }

    @Override
    public String handle(Job job) throws Exception {
        JsonNode root = objectMapper.readTree(job.getPayload() != null ? job.getPayload() : "{}");
        String url = root.path("url").asText("").trim();
        if (url.isEmpty() || !(url.startsWith("http://") || url.startsWith("https://"))) {
            throw new IllegalArgumentException("Webhook payload requires an http:// or https:// 'url'");
        }

        String method = root.path("method").asText("GET").toUpperCase();
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(5));

        if ("POST".equals(method)) {
            String body = root.has("body") ? objectMapper.writeValueAsString(root.get("body")) : "{}";
            reqBuilder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
        } else {
            reqBuilder.GET();
        }

        HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Webhook returned HTTP " + response.statusCode() + " from " + url);
        }

        String body = response.body() != null ? response.body() : "";
        String preview = body.length() > 300 ? body.substring(0, 300) + "..." : body;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("method", method);
        result.put("url", url);
        result.put("httpStatus", response.statusCode());
        result.put("responseBytes", body.length());
        result.put("preview", preview);
        result.put("completedAt", Instant.now().toString());

        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
    }
}
