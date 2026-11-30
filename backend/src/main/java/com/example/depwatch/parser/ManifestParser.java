package com.example.depwatch.parser;

import java.io.InputStream;
import java.util.List;

/**
 * Strategy interface for manifest parsers.
 *
 * Adding support for a new ecosystem means implementing this interface (and {@link
 * com.example.depwatch.registry.RegistryClient}) — no other changes required.
 */
public interface ManifestParser {
    Ecosystem ecosystem();
    List<Dependency> parse(InputStream in) throws ManifestParseException;
}
