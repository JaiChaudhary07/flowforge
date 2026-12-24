package com.flowforge.job;

import com.flowforge.job.dto.CreateJobRequest;
import com.flowforge.job.dto.JobResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobControllerTest {

    @Mock
    private JobService jobService;

    @InjectMocks
    private JobController jobController;

    @Test
    void submitAndListDelegateToService() {
        UUID id = UUID.randomUUID();
        JobResponse sample = new JobResponse(
                id, "email", "{}", JobPriority.DEFAULT, JobStatus.PENDING, 0, 3, null, null, null, Instant.now(), Instant.now()
        );
        CreateJobRequest request = new CreateJobRequest("email", "{}", JobPriority.DEFAULT, 3);
        when(jobService.submitJob(request)).thenReturn(sample);
        when(jobService.listJobs(JobStatus.PENDING, "email")).thenReturn(List.of(sample));

        assertEquals(id, jobController.submitJob(request).id());
        assertEquals(1, jobController.listJobs(JobStatus.PENDING, "email").size());
    }
}
