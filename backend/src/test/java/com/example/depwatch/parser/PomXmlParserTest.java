package com.example.depwatch.parser;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PomXmlParserTest {

    private final PomXmlParser parser = new PomXmlParser();

    @Test
    void parsesBasicDependencies() throws Exception {
        String pom = """
            <project>
              <dependencies>
                <dependency>
                  <groupId>org.springframework</groupId>
                  <artifactId>spring-core</artifactId>
                  <version>6.1.0</version>
                </dependency>
              </dependencies>
            </project>
            """;
        List<Dependency> deps = parser.parse(input(pom));
        assertThat(deps).hasSize(1);
        assertThat(deps.get(0).name()).isEqualTo("org.springframework:spring-core");
        assertThat(deps.get(0).version()).isEqualTo("6.1.0");
    }

    @Test
    void resolvesPropertyVersions() throws Exception {
        String pom = """
            <project>
              <properties>
                <jackson.version>2.17.0</jackson.version>
              </properties>
              <dependencies>
                <dependency>
                  <groupId>com.fasterxml.jackson.core</groupId>
                  <artifactId>jackson-databind</artifactId>
                  <version>${jackson.version}</version>
                </dependency>
              </dependencies>
            </project>
            """;
        List<Dependency> deps = parser.parse(input(pom));
        assertThat(deps.get(0).version()).isEqualTo("2.17.0");
    }

    @Test
    void unresolvedPropertyVersionIsNull() throws Exception {
        String pom = """
            <project>
              <dependencies>
                <dependency>
                  <groupId>com.example</groupId>
                  <artifactId>managed</artifactId>
                  <version>${undefined.version}</version>
                </dependency>
              </dependencies>
            </project>
            """;
        List<Dependency> deps = parser.parse(input(pom));
        assertThat(deps.get(0).version()).isNull();
    }

    /**
     * Security test: an XXE payload must be rejected, not processed.
     * This proves the DOCTYPE disallow feature is active.
     */
    @Test
    void xxePayloadIsRejected() {
        String xxe = """
            <?xml version="1.0"?>
            <!DOCTYPE foo [
              <!ENTITY xxe SYSTEM "file:///etc/passwd">
            ]>
            <project>
              <dependencies>
                <dependency>
                  <groupId>&xxe;</groupId>
                  <artifactId>evil</artifactId>
                </dependency>
              </dependencies>
            </project>
            """;
        assertThatThrownBy(() -> parser.parse(input(xxe)))
            .isInstanceOf(ManifestParseException.class);
    }

    @Test
    void malformedXmlThrowsParseException() {
        assertThatThrownBy(() -> parser.parse(input("<project><unclosed>")))
            .isInstanceOf(ManifestParseException.class);
    }

    // --- helper ---

    private ByteArrayInputStream input(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}
