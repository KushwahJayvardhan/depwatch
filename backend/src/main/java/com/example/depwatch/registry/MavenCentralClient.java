package com.example.depwatch.registry;

import com.example.depwatch.parser.Ecosystem;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Fetches the latest Maven release version from Maven Central metadata.
 *
 * Package names are expected as {@code groupId:artifactId} (the format produced by
 * {@link com.example.depwatch.parser.PomXmlParser}).
 */
@Component
class MavenCentralClient implements RegistryClient {

    // groupId and artifactId segments: letters, digits, dots, dashes, underscores
    private static final Pattern VALID_COORDINATE =
        Pattern.compile("^[A-Za-z0-9._-]+(:[A-Za-z0-9._-]+)+$");

    private final RestClient http;

    MavenCentralClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = builder
            .baseUrl("https://repo1.maven.org/maven2")
            .requestFactory(factory)
            .build();
    }

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.MAVEN;
    }

    @Override
    @Cacheable("latestVersions")
    public Optional<String> latestVersion(String coordinate) {
        if (!VALID_COORDINATE.matcher(coordinate).matches()) return Optional.empty();
        String[] parts = coordinate.split(":", 2);
        if (parts.length != 2) return Optional.empty();
        String groupPath = parts[0].replace('.', '/');
        String artifactId = parts[1];
        try {
            String xml = http.get()
                .uri("/{group}/{artifact}/maven-metadata.xml", groupPath, artifactId)
                .retrieve()
                .body(String.class);
            if (xml == null) return Optional.empty();
            return parseRelease(xml);
        } catch (RestClientException e) {
            return Optional.empty();
        }
    }

    private Optional<String> parseRelease(String xml) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            var nodes = doc.getElementsByTagName("release");
            if (nodes.getLength() > 0) {
                String v = nodes.item(0).getTextContent().trim();
                return v.isEmpty() ? Optional.empty() : Optional.of(v);
            }
            // Fall back to <latest> if <release> is absent
            nodes = doc.getElementsByTagName("latest");
            if (nodes.getLength() > 0) {
                String v = nodes.item(0).getTextContent().trim();
                return v.isEmpty() ? Optional.empty() : Optional.of(v);
            }
            return Optional.empty();
        } catch (SAXException | IOException | ParserConfigurationException e) {
            return Optional.empty();
        }
    }
}
