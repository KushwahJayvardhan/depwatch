package com.example.depwatch.scan;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class VersionComparatorTest {

    @ParameterizedTest(name = "[{index}] current={0} latest={1} -> {2}")
    @CsvSource({
        // Up to date
        "1.2.3, 1.2.3, UP_TO_DATE",
        "2.0.0, 2.0.0, UP_TO_DATE",
        // Patch behind
        "1.2.3, 1.2.4, PATCH_BEHIND",
        "0.0.1, 0.0.9, PATCH_BEHIND",
        // Minor behind
        "1.2.3, 1.3.0, MINOR_BEHIND",
        "1.0.0, 1.9.9, MINOR_BEHIND",
        // Major behind
        "1.2.3, 2.0.0, MAJOR_BEHIND",
        "0.9.9, 1.0.0, MAJOR_BEHIND",
        // Range specifiers — lower bound used
        "^1.2.3, 2.0.0, MAJOR_BEHIND",
        "~1.2.3, 1.3.0, MINOR_BEHIND",
        ">=1.2.0, 1.2.5, PATCH_BEHIND",
        ">=2.0 <3, 2.1.0, MINOR_BEHIND",
        // Pre-release stripped
        "1.0.0-beta.1, 1.0.0, UP_TO_DATE",
        "1.0.0-alpha, 1.1.0, MINOR_BEHIND",
        // Unknown specifiers
        "*, 1.0.0, UNKNOWN",
        "latest, 1.0.0, UNKNOWN",
        ",  1.0.0, UNKNOWN",
        "1.0.0, , UNKNOWN",
        // Null handled
        "null, 1.0.0, UNKNOWN",
        "1.0.0, null, UNKNOWN",
    })
    void classify(String current, String latest, String expected) {
        String c = "null".equals(current) ? null : current;
        String l = "null".equals(latest) ? null : latest;
        assertThat(VersionComparator.classify(c, l)).isEqualTo(Freshness.valueOf(expected));
    }
}
