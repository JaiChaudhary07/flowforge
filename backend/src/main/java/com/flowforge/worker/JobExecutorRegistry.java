package com.flowforge.worker;

import com.flowforge.job.Job;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JobExecutorRegistry {

    private final Map<String, JobHandler> handlers;

    public JobExecutorRegistry(List<JobHandler> handlerList) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(h -> h.type().toLowerCase(), Function.identity()));
    }

    public String execute(Job job) throws Exception {
        if (job.getPayload() != null && job.getPayload().contains("\"simulateFail\":true")) {
            throw new IllegalStateException("Simulated job failure for job " + job.getId());
        }

        JobHandler handler = handlers.get(job.getType().toLowerCase());
        if (handler != null) {
            return handler.handle(job);
        }

        // Default demo handler for custom/unregistered types
        Thread.sleep(400);
        return "Completed generic job type='" + job.getType() + "'";
    }
}
