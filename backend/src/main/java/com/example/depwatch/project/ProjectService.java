package com.example.depwatch.project;

import com.example.depwatch.parser.*;
import com.example.depwatch.scan.Freshness;
import com.example.depwatch.scan.ScanResult;
import com.example.depwatch.scan.ScanService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);

    private final ProjectRepository projects;
    private final DependencyRepository deps;
    private final UserRepository users;
    private final Map<Ecosystem, ManifestParser> parsers;
    private final ScanService scanner;

    public ProjectService(ProjectRepository projects, DependencyRepository deps,
                          UserRepository users, List<ManifestParser> parserList,
                          ScanService scanner) {
        this.projects = projects;
        this.deps = deps;
        this.users = users;
        this.scanner = scanner;
        this.parsers = parserList.stream()
            .collect(Collectors.toMap(ManifestParser::ecosystem, p -> p));
    }

    @Transactional
    public ProjectResponse createAndScan(Long userId, String projectName, MultipartFile file) {
        User user = users.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Ecosystem eco = ecosystemFromFilename(file.getOriginalFilename());
        ManifestParser parser = parsers.get(eco);

        List<Dependency> parsed;
        try {
            parsed = parser.parse(file.getInputStream());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read uploaded file");
        } catch (ManifestParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parse error: " + e.getMessage());
        }

        Project project = projects.save(new Project(user, projectName, eco));
        return scanAndPersist(project, eco, parsed);
    }

    public List<ProjectResponse> listProjects(Long userId) {
        return projects.findByUserId(userId).stream()
            .map(p -> buildSummary(p, deps.findByProjectId(p.getId())))
            .toList();
    }

    public List<DependencyResponse> getDependencies(Long userId, Long projectId,
                                                     String status, Boolean vulnerable) {
        // Owner check: returns 404 so we don't reveal that another user's project exists (IDOR prevention)
        projects.findByIdAndUserId(projectId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return deps.findFiltered(projectId, status, vulnerable).stream()
            .map(DependencyResponse::from)
            .toList();
    }

    @Transactional
    public ProjectResponse rescan(Long userId, Long projectId) {
        Project project = projects.findByIdAndUserId(projectId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<DependencyRecord> existing = deps.findByProjectId(projectId);
        List<Dependency> asDeps = existing.stream()
            .map(d -> new Dependency(d.getName(), d.getCurrentVersion()))
            .toList();
        deps.deleteByProjectId(projectId);
        return scanAndPersist(project, project.getEcosystem(), asDeps);
    }

    @Transactional
    public void delete(Long userId, Long projectId) {
        Project project = projects.findByIdAndUserId(projectId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        projects.delete(project);
    }

    // --- internals ---

    private ProjectResponse scanAndPersist(Project project, Ecosystem eco, List<Dependency> parsed) {
        List<ScanResult> results = scanner.scan(eco, parsed);
        List<DependencyRecord> records = results.stream()
            .map(r -> new DependencyRecord(
                project,
                r.dependency().name(),
                r.dependency().version(),
                r.latestVersion(),
                r.freshness().name(),
                r.vulnerable(),
                r.vulnIds().isEmpty() ? null : String.join(",", r.vulnIds())
            ))
            .toList();
        deps.saveAll(records);
        project.setLastScannedAt(OffsetDateTime.now());
        projects.save(project);
        return buildSummary(project, records);
    }

    private ProjectResponse buildSummary(Project project, List<DependencyRecord> records) {
        int total = records.size();
        int outdated = (int) records.stream()
            .filter(r -> !r.getStatus().equals(Freshness.UP_TO_DATE.name()) &&
                         !r.getStatus().equals(Freshness.UNKNOWN.name()))
            .count();
        int major = (int) records.stream()
            .filter(r -> r.getStatus().equals(Freshness.MAJOR_BEHIND.name()))
            .count();
        int vuln = (int) records.stream().filter(DependencyRecord::isVulnerable).count();
        return new ProjectResponse(
            project.getId(), project.getName(), project.getEcosystem().name(),
            project.getLastScannedAt(), total, outdated, major, vuln
        );
    }

    private Ecosystem ecosystemFromFilename(String filename) {
        if (filename == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing filename");
        return switch (filename.toLowerCase()) {
            case "package.json"      -> Ecosystem.NPM;
            case "pom.xml"           -> Ecosystem.MAVEN;
            case "requirements.txt"  -> Ecosystem.PYPI;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Unsupported manifest: " + filename);
        };
    }
}
