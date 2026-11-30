package com.example.depwatch.vuln;

import com.example.depwatch.parser.Ecosystem;
import com.example.depwatch.scan.ScanResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks all dependencies in a single batch call to OSV.dev.
 *
 * <p>OSV ecosystem names differ from our internal {@link Ecosystem} enum:
 * npm → "npm", PYPI → "PyPI", MAVEN → "Maven" (package name as "groupId:artifactId").</p>
 *
 * <p>Entries without a resolved version are skipped (we have nothing to query).</p>
 */
@Component
public class OsvClient {

    private static final Logger log = LoggerFactory.getLogger(OsvClient.class);
    private static final String OSV_BATCH_URL = "https://api.osv.dev/v1/querybatch";

    private final RestClient http;
    private final ObjectMapper mapper;

    OsvClient(RestClient.Builder builder, ObjectMapper mapper) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.http = builder.requestFactory(factory).build();
        this.mapper = mapper;
    }

    /**
     * Enriches {@code results} with vulnerability data, issuing a single batch request.
     * Entries whose current version is null are passed through unchanged.
     */
    public List<ScanResult> enrich(Ecosystem eco, List<ScanResult> results) {
        // Build a list of queryable indices (those with a known version)
        List<Integer> queryIndices = new ArrayList<>();
        ArrayNode queries = mapper.createArrayNode();
        for (int i = 0; i < results.size(); i++) {
            ScanResult r = results.get(i);
            String version = r.dependency().version();
            if (version == null || version.isBlank()) continue;
            ObjectNode q = mapper.createObjectNode();
            ObjectNode pkg = mapper.createObjectNode();
            pkg.put("name", osvName(eco, r.dependency().name()));
            pkg.put("ecosystem", osvEcosystem(eco));
            q.set("package", pkg);
            q.put("version", stripRange(version));
            queries.add(q);
            queryIndices.add(i);
        }

        if (queries.isEmpty()) return results;

        try {
            ObjectNode body = mapper.createObjectNode();
            body.set("queries", queries);
            JsonNode response = http.post()
                .uri(OSV_BATCH_URL)
                .body(body)
                .retrieve()
                .body(JsonNode.class);

            if (response == null) return results;
            JsonNode responseResults = response.path("results");

            List<ScanResult> enriched = new ArrayList<>(results);
            for (int qi = 0; qi < queryIndices.size(); qi++) {
                int resultIdx = queryIndices.get(qi);
                JsonNode vulns = responseResults.path(qi).path("vulns");
                if (vulns.isArray() && !vulns.isEmpty()) {
                    List<String> ids = new ArrayList<>();
                    vulns.forEach(v -> ids.add(v.path("id").asText()));
                    enriched.set(resultIdx, results.get(resultIdx).withVulns(true, ids));
                }
            }
            return enriched;
        } catch (RestClientException e) {
            log.warn("OSV batch request failed, skipping vulnerability data: {}", e.getMessage());
            return results;
        }
    }

    // --- helpers ---

    private String osvEcosystem(Ecosystem eco) {
        return switch (eco) {
            case NPM   -> "npm";
            case PYPI  -> "PyPI";
            case MAVEN -> "Maven";
        };
    }

    private String osvName(Ecosystem eco, String name) {
        // Maven uses "groupId:artifactId" which is already our internal format
        return name;
    }

    /** Reduces a range specifier to its lower bound numeric version for OSV lookup. */
    private String stripRange(String version) {
        // Strip leading operators, take first token
        return version.replaceAll("^[^0-9]*", "").split("[,\\s]")[0];
    }
}
