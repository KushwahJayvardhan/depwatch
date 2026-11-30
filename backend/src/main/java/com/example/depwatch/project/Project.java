package com.example.depwatch.project;

import com.example.depwatch.parser.Ecosystem;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Ecosystem ecosystem;

    @Column(name = "last_scanned_at")
    private OffsetDateTime lastScannedAt;

    protected Project() {}

    public Project(User user, String name, Ecosystem ecosystem) {
        this.user = user;
        this.name = name;
        this.ecosystem = ecosystem;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getName() { return name; }
    public Ecosystem getEcosystem() { return ecosystem; }
    public OffsetDateTime getLastScannedAt() { return lastScannedAt; }
    public void setLastScannedAt(OffsetDateTime t) { this.lastScannedAt = t; }
}
