package com.example.depwatch.parser;

/**
 * A single dependency entry extracted from a manifest file.
 * {@code version} may be null when it cannot be resolved (e.g. managed by a parent POM or BOM);
 * such entries are reported as UNKNOWN rather than being dropped.
 */
public record Dependency(String name, String version) {}
