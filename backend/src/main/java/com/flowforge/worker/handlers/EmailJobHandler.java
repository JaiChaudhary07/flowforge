package com.flowforge.worker.handlers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.job.Job;
import com.flowforge.worker.JobHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class EmailJobHandler implements JobHandler {

    private final ObjectMapper objectMapper;

    public EmailJobHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String type() {
        return "email";
    }

    @Override
    public String handle(Job job) throws Exception {
        JsonNode root = objectMapper.readTree(job.getPayload() != null ? job.getPayload() : "{}");
        String to = root.path("to").asText("").trim();
        if (to.isEmpty() || !to.contains("@")) {
            throw new IllegalArgumentException("Invalid or missing 'to' email address in payload");
        }
        String subject = root.path("subject").asText("FlowForge Notification");
        String body = root.path("body").asText("");

        // Simulated SMTP dispatch latency
        Thread.sleep(300);

        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(
                java.util.Map.of(
                        "status", "SENT_SIMULATED",
                        "messageId", UUID.randomUUID().toString(),
                        "to", to,
                        "subject", subject,
                        "bodyLength", body.length(),
                        "sentAt", Instant.now().toString()
                )
        );
    }
}
