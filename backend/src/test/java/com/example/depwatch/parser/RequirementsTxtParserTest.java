package com.example.depwatch.parser;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementsTxtParserTest {

    private final RequirementsTxtParser parser = new RequirementsTxtParser();

    @Test
    void parsesPinnedVersions() throws Exception {
        List<Dependency> deps = parser.parse(input("requests==2.31.0\nflask==3.0.0"));
        assertThat(deps).extracting(Dependency::name).containsExactly("requests", "flask");
        assertThat(deps).extracting(Dependency::version).containsExactly("2.31.0", "3.0.0");
    }

    @Test
    void skipsCommentsAndBlankLines() throws Exception {
        List<Dependency> deps = parser.parse(input("# a comment\n\nrequests==2.31.0"));
        assertThat(deps).hasSize(1);
    }

    @Test
    void skipsOptionLines() throws Exception {
        List<Dependency> deps = parser.parse(input("-r base.txt\n-e .\nrequests==2.31.0"));
        assertThat(deps).hasSize(1);
    }

    @Test
    void skipsVcsAndUrlRequirements() throws Exception {
        List<Dependency> deps = parser.parse(input(
            "git+https://github.com/user/repo.git\nhttp://example.com/pkg.tar.gz\nrequests==2.31.0"
        ));
        assertThat(deps).hasSize(1);
    }

    @Test
    void noVersionRecordedAsNull() throws Exception {
        List<Dependency> deps = parser.parse(input("requests"));
        assertThat(deps).hasSize(1);
        assertThat(deps.get(0).version()).isNull();
    }

    @Test
    void rangeSpecifierUsesLowerBound() throws Exception {
        List<Dependency> deps = parser.parse(input("requests>=2.0,<3"));
        assertThat(deps).hasSize(1);
        assertThat(deps.get(0).version()).isEqualTo("2.0");
    }

    @Test
    void inlineCommentStripped() throws Exception {
        List<Dependency> deps = parser.parse(input("requests==2.31.0 # production"));
        assertThat(deps.get(0).version()).isEqualTo("2.31.0");
    }

    // --- helper ---

    private ByteArrayInputStream input(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
