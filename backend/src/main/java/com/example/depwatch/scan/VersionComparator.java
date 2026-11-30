package com.example.depwatch.scan;

/**
 * Simple semver-style comparison between a {@code current} version specifier and a {@code latest}
 * version string fetched from a registry.
 *
 * <h3>Known limits (documented tradeoffs)</h3>
 * <ul>
 *   <li>Range specifiers ({@code ^1.2.3}, {@code >=2.0 <3}, {@code ~1.2}) are reduced to their
 *       lower numeric bound. We compare against the installed version the manifest declares, not
 *       against whatever the resolver actually chose — lockfile support is a stretch goal.</li>
 *   <li>Pre-release labels ({@code 1.0.0-beta.1}) are stripped for comparison purposes. If the
 *       registry returns a pre-release as {@code latest}, the result may be misleading.</li>
 *   <li>Non-numeric specifiers ({@code *}, {@code latest}, git URLs) are reported as UNKNOWN.</li>
 * </ul>
 */
public final class VersionComparator {

    private VersionComparator() {}

    public static Freshness classify(String current, String latest) {
        int[] c = parts(current);
        int[] l = parts(latest);
        if (c == null || l == null) return Freshness.UNKNOWN;
        if (l[0] > c[0]) return Freshness.MAJOR_BEHIND;
        if (l[0] == c[0] && l[1] > c[1]) return Freshness.MINOR_BEHIND;
        if (l[0] == c[0] && l[1] == c[1] && l[2] > c[2]) return Freshness.PATCH_BEHIND;
        return Freshness.UP_TO_DATE;
    }

    /**
     * Extracts the [major, minor, patch] tuple from a version string.
     * Returns {@code null} when the string cannot be reduced to digits (e.g. {@code *}).
     */
    static int[] parts(String v) {
        if (v == null) return null;
        // Strip leading non-digit range chars: ^, ~, >=, <=, >, <, =, spaces
        String cleaned = v.replaceAll("^[^0-9]*", "");
        // Take only the first version token (before any space, comma, pipe, range operator)
        String first = cleaned.split("[-+\\s,<>=|]")[0];
        if (first.isEmpty()) return null;  // "*", "latest", plain git URL, etc.
        String[] segments = first.split("\\.");
        int[] result = new int[3];
        for (int i = 0; i < 3 && i < segments.length; i++) {
            try {
                result[i] = Integer.parseInt(segments[i]);
            } catch (NumberFormatException e) {
                result[i] = 0;
            }
        }
        return result;
    }
}
