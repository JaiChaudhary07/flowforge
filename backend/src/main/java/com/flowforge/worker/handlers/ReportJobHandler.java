package com.flowforge.worker.handlers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.job.Job;
import com.flowforge.job.JobRepository;
import com.flowforge.job.JobStatus;
import com.flowforge.worker.JobHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.StreamSupport;

@Component
public class ReportJobHandler implements JobHandler {

    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;

    public ReportJobHandler(ObjectMapper objectMapper, JobRepository jobRepository) {
        this.objectMapper = objectMapper;
        this.jobRepository = jobRepository;
    }

    @Override
    public String type() {
        return "report";
    }

    @Override
    public String handle(Job job) throws Exception {
        JsonNode root = objectMapper.readTree(job.getPayload() != null ? job.getPayload() : "{}");
        String title = root.path("title").asText("FlowForge Queue Snapshot");

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("title", title);
        report.put("generatedAt", Instant.now().toString());

        JsonNode valuesNode = root.path("values");
        if (valuesNode.isArray() && !valuesNode.isEmpty()) {
            DoubleSummaryStatistics stats = StreamSupport.stream(valuesNode.spliterator(), false)
                    .filter(JsonNode::isNumber)
                    .mapToDouble(JsonNode::asDouble)
                    .summaryStatistics();
            report.put("mode", "numeric_summary");
            report.put("count", stats.getCount());
            report.put("sum", stats.getSum());
            report.put("avg", stats.getCount() > 0 ? stats.getAverage() : 0);
            report.put("min", stats.getCount() > 0 ? stats.getMin() : 0);
            report.put("max", stats.getCount() > 0 ? stats.getMax() : 0);
        } else {
            Map<String, Long> statusCounts = new LinkedHashMap<>();
            long total = 0;
            for (JobStatus status : JobStatus.values()) {
                long count = jobRepository.countByStatus(status);
                statusCounts.put(status.name(), count);
                total += count;
            }
            report.put("mode", "queue_snapshot");
            report.put("totalJobs", total);
            report.put("byStatus", statusCounts);
        }

        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(report);
    }
}
