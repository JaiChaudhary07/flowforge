package com.flowforge.worker;

import com.flowforge.job.Job;

public interface JobHandler {
    String type();
    String handle(Job job) throws Exception;
}
