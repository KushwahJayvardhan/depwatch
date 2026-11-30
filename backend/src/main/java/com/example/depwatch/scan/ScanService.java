package com.example.depwatch.scan;

import com.example.depwatch.parser.Dependency;
import com.example.depwatch.parser.Ecosystem;
import com.example.depwatch.registry.RegistryClient;
import com.example.depwatch.vuln.OsvClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * Orchestrates a full scan: parallel registry lookups + OSV vulnerability batch check.
 *
 * Virtual threads make the fan-out over many slow HTTP calls simple and cheap.
 */
@Service
public class ScanService {

    private final Map<Ecosystem, RegistryClient> clients;
    private final OsvClient osv;

    public ScanService(List<RegistryClient> clients, OsvClient osv) {
        this.clients = clients.stream()
            .collect(Collectors.toMap(RegistryClient::ecosystem, c -> c));
        this.osv = osv;
    }

    /**
     * Scans {@code deps} for the given {@code ecosystem}, returning one {@link ScanResult} per
     * dependency enriched with freshness classification and vulnerability data.
     */
    public List<ScanResult> scan(Ecosystem ecosystem, List<Dependency> deps) {
        RegistryClient client = clients.get(ecosystem);
        if (client == null) {
            throw new IllegalArgumentException("No registry client registered for " + ecosystem);
        }
        try (var exec = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ScanResult>> futures = deps.stream()
                .map(dep -> exec.submit(() -> {
                    String latest = client.latestVersion(dep.name()).orElse(null);
                    return new ScanResult(dep, latest, VersionComparator.classify(dep.version(), latest));
                }))
                .toList();
            List<ScanResult> results = futures.stream()
                .map(ScanService::join)
                .collect(Collectors.toList());
            return osv.enrich(ecosystem, results);
        }
    }

    private static ScanResult join(Future<ScanResult> f) {
        try {
            return f.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Scan interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Scan task failed", e.getCause());
        }
    }
}
