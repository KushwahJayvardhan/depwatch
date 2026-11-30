package com.example.depwatch.project;

import java.time.OffsetDateTime;

public record ProjectResponse(
    Long id,
    String name,
    String ecosystem,
    OffsetDateTime lastScannedAt,
    int total,
    int outdated,
    int majorBehind,
    int vulnerable
) {}
