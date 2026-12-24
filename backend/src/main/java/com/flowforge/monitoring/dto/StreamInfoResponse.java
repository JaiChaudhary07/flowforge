package com.flowforge.monitoring.dto;

import java.util.List;
import java.util.Map;

public record StreamInfoResponse(
        String name,
        String streamKey,
        long length,
        long pending,
        List<StreamEntry> recentEntries
) {
    public record StreamEntry(
            String id,
            Map<String, String> fields
    ) {
    }
}
