package com.example.depwatch.parser;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses pip-style requirements.txt files.
 *
 * Supported:
 * <ul>
 *   <li>{@code name==1.2.3}         — exact pin</li>
 *   <li>{@code name>=1.2,<3}        — range (lower bound used)</li>
 *   <li>{@code name}                — no version; recorded as UNKNOWN</li>
 *   <li>Comment lines ({@code #…}) and blank lines — skipped</li>
 *   <li>Option lines ({@code -r}, {@code -e}, {@code -c}, etc.) — skipped</li>
 *   <li>URL/VCS requirements ({@code git+https://…}, {@code http://…}) — skipped</li>
 * </ul>
 */
@Component
class RequirementsTxtParser implements ManifestParser {

    // Captures: group 1 = package name, group 2 = version specifier (may be absent)
    private static final Pattern DEP_LINE =
        Pattern.compile("^([A-Za-z0-9]([A-Za-z0-9._-]*[A-Za-z0-9])?)" +
                        "(?:\\[.*?])?(?:\\s*([=!<>~^]+)\\s*([^,;\\s]+))?");

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.PYPI;
    }

    @Override
    public List<Dependency> parse(InputStream in) throws ManifestParseException {
        List<Dependency> deps = new ArrayList<>();
        try (var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("-")) continue;
                // Skip VCS / URL requirements
                if (line.startsWith("http://") || line.startsWith("https://") ||
                    line.startsWith("git+") || line.startsWith("svn+") || line.startsWith("hg+")) continue;
                // Strip inline comment
                int commentIdx = line.indexOf(" #");
                if (commentIdx > 0) line = line.substring(0, commentIdx).trim();

                Matcher m = DEP_LINE.matcher(line);
                if (!m.find()) continue;
                String name = m.group(1);
                // If the operator is == we have a pinned version; otherwise treat as range → lower bound
                String operator = m.group(3);
                String versionPart = m.group(4);
                String version = null;
                if (operator != null && versionPart != null) {
                    if (operator.equals("==")) {
                        version = versionPart;
                    } else {
                        // e.g. >=1.2 — record lower bound so VersionComparator can compare
                        version = versionPart;
                    }
                }
                deps.add(new Dependency(name, version));
            }
        } catch (IOException e) {
            throw new ManifestParseException("Could not read requirements.txt", e);
        }
        return deps;
    }
}
