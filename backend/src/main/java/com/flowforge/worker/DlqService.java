package com.flowforge.worker;

import com.flowforge.job.Job;
import com.flowforge.job.JobRepository;
import com.flowforge.job.JobService;
import com.flowforge.job.JobStatus;
import com.flowforge.job.dto.JobResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DlqService {

    private final JobRepository jobRepository;
    private final JobService jobService;
    private final StringRedisTemplate redisTemplate;

    @Value("${flowforge.streams.dlq}")
    private String dlqStream;

    public DlqService(
            JobRepository jobRepository,
            JobService jobService,
            StringRedisTemplate redisTemplate
    ) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listDlqJobs() {
        List<Job> jobs = jobRepository.findByStatusOrderByCreatedAtDesc(JobStatus.DLQ);
        return jobs.stream().map(JobResponse::from).toList();
    }

    @Transactional
    public JobResponse requeue(UUID jobId) {
        return jobService.retryJob(jobId);
    }

    @Transactional
    public int retryAll() {
        List<Job> dlqJobs = jobRepository.findByStatusOrderByCreatedAtDesc(JobStatus.DLQ);
        for (Job job : dlqJobs) {
            jobService.retryJob(job.getId());
        }
        return dlqJobs.size();
    }

    @Transactional
    public long clearAll() {
        long deleted = jobRepository.deleteByStatus(JobStatus.DLQ);
        try {
            redisTemplate.delete(dlqStream);
        } catch (Exception ignored) {
            // Stream may already be empty
        }
        return deleted;
    }
}
