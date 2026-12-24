package com.flowforge.job;

import com.flowforge.job.dto.CreateJobRequest;
import com.flowforge.job.dto.JobResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse submitJob(@Valid @RequestBody CreateJobRequest request) {
        return jobService.submitJob(request);
    }

    @GetMapping
    public List<JobResponse> listJobs(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) String q
    ) {
        return jobService.listJobs(status, q);
    }

    @GetMapping("/{id}")
    public JobResponse getJob(@PathVariable UUID id) {
        return jobService.getJob(id);
    }

    @PostMapping("/{id}/cancel")
    public JobResponse cancelJob(@PathVariable UUID id) {
        return jobService.cancelJob(id);
    }

    @PostMapping("/{id}/retry")
    public JobResponse retryJob(@PathVariable UUID id) {
        return jobService.retryJob(id);
    }
}
