package com.example.depwatch.scan;

import com.example.depwatch.parser.Dependency;

import java.util.List;

/**
 * Result of scanning a single dependency: its resolved latest version, freshness, and
 * any vulnerability IDs from OSV (populated after the batch vuln check).
 */
public record ScanResult(
    Dependency dependency,
    String latestVersion,
    Freshness freshness,
    boolean vulnerable,
    List<String> vulnIds
) {
    /** Convenience constructor before vuln enrichment. */
    public ScanResult(Dependency dependency, String latestVersion, Freshness freshness) {
        this(dependency, latestVersion, freshness, false, List.of());
    }

    public ScanResult withVulns(boolean vulnerable, List<String> vulnIds) {
        return new ScanResult(dependency, latestVersion, freshness, vulnerable, vulnIds);
    }
}
