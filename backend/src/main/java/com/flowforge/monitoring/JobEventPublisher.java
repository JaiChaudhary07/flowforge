package com.flowforge.monitoring;

import com.flowforge.job.Job;
import com.flowforge.monitoring.dto.JobEventMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class JobEventPublisher {

    public static final String JOBS_TOPIC = "/topic/jobs";

    private final SimpMessagingTemplate messagingTemplate;

    public JobEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(Job job) {
        messagingTemplate.convertAndSend(JOBS_TOPIC, JobEventMessage.from(job));
    }
}
