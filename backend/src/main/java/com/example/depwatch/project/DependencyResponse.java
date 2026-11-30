package com.example.depwatch.project;

import java.util.Arrays;
import java.util.List;

public record DependencyResponse(
    Long id,
    String name,
    String currentVersion,
    String latestVersion,
    String status,
    boolean vulnerable,
    List<String> vulnIds
) {
    static DependencyResponse from(DependencyRecord r) {
        List<String> ids = r.getVulnIds() != null && !r.getVulnIds().isBlank()
            ? Arrays.asList(r.getVulnIds().split(","))
            : List.of();
        return new DependencyResponse(
            r.getId(), r.getName(), r.getCurrentVersion(),
            r.getLatestVersion(), r.getStatus(), r.isVulnerable(), ids
        );
    }
}
