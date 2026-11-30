package com.example.depwatch.project;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "dependencies")
public class DependencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "current_version", length = 100)
    private String currentVersion;

    @Column(name = "latest_version", length = 100)
    private String latestVersion;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false)
    private boolean vulnerable = false;

    /** Comma-separated OSV vulnerability IDs, or null. */
    @Column(name = "vuln_ids")
    private String vulnIds;

    @Column(name = "scanned_at", nullable = false)
    private OffsetDateTime scannedAt = OffsetDateTime.now();

    protected DependencyRecord() {}

    public DependencyRecord(Project project, String name, String currentVersion,
                            String latestVersion, String status,
                            boolean vulnerable, String vulnIds) {
        this.project = project;
        this.name = name;
        this.currentVersion = currentVersion;
        this.latestVersion = latestVersion;
        this.status = status;
        this.vulnerable = vulnerable;
        this.vulnIds = vulnIds;
        this.scannedAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public String getName() { return name; }
    public String getCurrentVersion() { return currentVersion; }
    public String getLatestVersion() { return latestVersion; }
    public String getStatus() { return status; }
    public boolean isVulnerable() { return vulnerable; }
    public String getVulnIds() { return vulnIds; }
    public OffsetDateTime getScannedAt() { return scannedAt; }
}
