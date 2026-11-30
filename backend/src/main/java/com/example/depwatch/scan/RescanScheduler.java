package com.example.depwatch.scan;

import com.example.depwatch.parser.Dependency;
import com.example.depwatch.project.*;
import com.example.depwatch.vuln.OsvClient;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Nightly re-scan of all projects at 03:00 UTC.
 * ShedLock prevents duplicate runs when multiple API instances are deployed.
 */
@Component
public class RescanScheduler {

    private static final Logger log = LoggerFactory.getLogger(RescanScheduler.class);

    private final ProjectRepository projects;
    private final DependencyRepository deps;
    private final ScanService scanner;

    public RescanScheduler(ProjectRepository projects, DependencyRepository deps, ScanService scanner) {
        this.projects = projects;
        this.deps = deps;
        this.scanner = scanner;
    }

    @Scheduled(cron = "0 0 3 * * *")
    @SchedulerLock(name = "nightly-rescan", lockAtMostFor = "PT1H")
    @Transactional
    public void rescanAll() {
        List<Project> all = projects.findAll();
        log.info("Nightly rescan: {} projects", all.size());
        for (Project project : all) {
            try {
                List<DependencyRecord> existing = deps.findByProjectId(project.getId());
                List<Dependency> asDeps = existing.stream()
                    .map(d -> new Dependency(d.getName(), d.getCurrentVersion()))
                    .toList();
                deps.deleteByProjectId(project.getId());
                List<ScanResult> results = scanner.scan(project.getEcosystem(), asDeps);
                List<DependencyRecord> records = results.stream()
                    .map(r -> new DependencyRecord(
                        project, r.dependency().name(), r.dependency().version(),
                        r.latestVersion(), r.freshness().name(), r.vulnerable(),
                        r.vulnIds().isEmpty() ? null : String.join(",", r.vulnIds())
                    ))
                    .toList();
                deps.saveAll(records);
                project.setLastScannedAt(OffsetDateTime.now());
                projects.save(project);
            } catch (Exception e) {
                log.error("Rescan failed for project {}: {}", project.getId(), e.getMessage());
            }
        }
        log.info("Nightly rescan complete");
    }
}
