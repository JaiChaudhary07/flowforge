package com.flowforge.worker.handlers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.job.Job;
import com.flowforge.worker.JobHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class EmailJobHandler implements JobHandler {

    private final ObjectMapper objectMapper;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final HttpClient httpClient;

    @Value("${flowforge.email.provider:}")
    private String configuredProvider;

    @Value("${flowforge.email.from:FlowForge <onboarding@resend.dev>}")
    private String fromAddress;

    @Value("${flowforge.email.resend-api-key:}")
    private String resendApiKey;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    public EmailJobHandler(ObjectMapper objectMapper, ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.objectMapper = objectMapper;
        this.mailSenderProvider = mailSenderProvider;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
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
        String body = root.path("body").asText("Hello from FlowForge.");

        String mode = resolveProvider();
        return switch (mode) {
            case "resend" -> sendViaResend(to, subject, body);
            case "smtp" -> sendViaSmtp(to, subject, body);
            default -> sendSimulated(to, subject, body);
        };
    }

    String resolveProvider() {
        if (configuredProvider != null && !configuredProvider.isBlank()) {
            return configuredProvider.trim().toLowerCase();
        }
        if (resendApiKey != null && !resendApiKey.isBlank()) {
            return "resend";
        }
        if (smtpHost != null && !smtpHost.isBlank()) {
            return "smtp";
        }
        return "simulated";
    }

    private String sendViaResend(String to, String subject, String body) throws Exception {
        if (resendApiKey == null || resendApiKey.isBlank()) {
            throw new IllegalStateException("EMAIL_PROVIDER=resend requires RESEND_API_KEY");
        }
        Map<String, Object> payload = Map.of(
                "from", fromAddress,
                "to", List.of(to),
                "subject", subject,
                "text", body
        );
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.resend.com/emails"))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + resendApiKey.trim())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Resend API error HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode resJson = objectMapper.readTree(response.body());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "SENT_RESEND");
        result.put("messageId", resJson.path("id").asText("unknown"));
        result.put("from", fromAddress);
        result.put("to", to);
        result.put("subject", subject);
        result.put("sentAt", Instant.now().toString());
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
    }

    private String sendViaSmtp(String to, String subject, String body) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException("JavaMailSender is not configured; check SPRING_MAIL_HOST/USERNAME/PASSWORD");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(extractPlainEmail(fromAddress));
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "SENT_SMTP");
        result.put("smtpHost", smtpHost);
        result.put("to", to);
        result.put("subject", subject);
        result.put("sentAt", Instant.now().toString());
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        } catch (Exception ex) {
            return "SENT_SMTP to " + to;
        }
    }

    private String sendSimulated(String to, String subject, String body) throws Exception {
        Thread.sleep(300);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "SENT_SIMULATED");
        result.put("note", "Set RESEND_API_KEY (Render Free) or SPRING_MAIL_HOST (local/SMTP) to deliver real emails");
        result.put("messageId", UUID.randomUUID().toString());
        result.put("to", to);
        result.put("subject", subject);
        result.put("bodyLength", body.length());
        result.put("sentAt", Instant.now().toString());
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
    }

    private String extractPlainEmail(String raw) {
        int start = raw.indexOf('<');
        int end = raw.indexOf('>');
        if (start >= 0 && end > start) {
            return raw.substring(start + 1, end).trim();
        }
        return raw.trim();
    }
}
