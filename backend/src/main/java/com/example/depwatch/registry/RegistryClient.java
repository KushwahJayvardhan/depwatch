package com.example.depwatch.registry;

import com.example.depwatch.parser.Ecosystem;

import java.util.Optional;

/**
 * Strategy interface for registry lookups.
 *
 * Adding a new ecosystem means implementing this interface and {@link
 * com.example.depwatch.parser.ManifestParser} — no other changes required.
 */
public interface RegistryClient {
    Ecosystem ecosystem();
    Optional<String> latestVersion(String packageName);
}
