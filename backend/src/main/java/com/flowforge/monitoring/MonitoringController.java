package com.flowforge.monitoring;

import com.flowforge.job.dto.JobResponse;
import com.flowforge.monitoring.dto.QueueMetricsResponse;
import com.flowforge.monitoring.dto.StreamInfoResponse;
import com.flowforge.worker.DlqService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final DlqService dlqService;

    public MonitoringController(MonitoringService monitoringService, DlqService dlqService) {
        this.monitoringService = monitoringService;
        this.dlqService = dlqService;
    }

    @GetMapping("/metrics")
    public QueueMetricsResponse metrics() {
        return monitoringService.getMetrics();
    }

    @GetMapping("/streams")
    public List<StreamInfoResponse> streams() {
        return monitoringService.getStreams();
    }

    @GetMapping("/dlq")
    public List<JobResponse> listDlq() {
        return dlqService.listDlqJobs();
    }

    @PostMapping("/dlq/{id}/requeue")
    public JobResponse requeue(@PathVariable UUID id) {
        return dlqService.requeue(id);
    }

    @PostMapping("/dlq/retry-all")
    public Map<String, Integer> retryAllDlq() {
        return Map.of("requeuedCount", dlqService.retryAll());
    }

    @DeleteMapping("/dlq")
    public Map<String, Long> clearDlq() {
        return Map.of("deletedCount", dlqService.clearAll());
    }
}
