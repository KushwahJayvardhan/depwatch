package com.example.depwatch.parser;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PackageJsonParserTest {

    private final PackageJsonParser parser = new PackageJsonParser();

    @Test
    void parsesProductionAndDevDependencies() throws Exception {
        String json = """
            {
              "name": "my-app",
              "dependencies": { "react": "^18.2.0", "axios": "1.6.0" },
              "devDependencies": { "vitest": "~1.0.0" }
            }
            """;
        List<Dependency> deps = parser.parse(input(json));
        assertThat(deps).extracting(Dependency::name)
            .containsExactlyInAnyOrder("react", "axios", "vitest");
        assertThat(dep(deps, "react").version()).isEqualTo("^18.2.0");
        assertThat(dep(deps, "axios").version()).isEqualTo("1.6.0");
    }

    @Test
    void emptyDependenciesReturnsEmptyList() throws Exception {
        String json = "{ \"name\": \"minimal\" }";
        assertThat(parser.parse(input(json))).isEmpty();
    }

    @Test
    void malformedJsonThrowsParseException() {
        assertThatThrownBy(() -> parser.parse(input("not json")))
            .isInstanceOf(ManifestParseException.class);
    }

    @Test
    void emptyInputThrowsParseException() {
        assertThatThrownBy(() -> parser.parse(input("")))
            .isInstanceOf(ManifestParseException.class);
    }

    // --- helpers ---

    private ByteArrayInputStream input(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    private Dependency dep(List<Dependency> deps, String name) {
        return deps.stream().filter(d -> d.name().equals(name)).findFirst().orElseThrow();
    }
}
