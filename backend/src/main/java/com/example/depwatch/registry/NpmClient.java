package com.example.depwatch.registry;

import com.example.depwatch.parser.Ecosystem;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Fetches the latest npm version from {@code https://registry.npmjs.org/{name}/latest}.
 *
 * Security notes:
 * <ul>
 *   <li>Package names are validated against a strict allowlist regex before being interpolated
 *       into the URL — this prevents path-injection / SSRF-style manipulation.</li>
 *   <li>Connect and read timeouts are set to prevent slow-loris DoS from the registry.</li>
 *   <li>{@code @Cacheable} keeps the 6-hour Caffeine cache; call this from another bean so the
 *       Spring proxy intercepts the annotation.</li>
 * </ul>
 */
@Component
class NpmClient implements RegistryClient {

    // npm scoped (@scope/name) and plain package name allowlist
    private static final Pattern VALID_NAME =
        Pattern.compile("^(@[a-z0-9-~][a-z0-9-._~]*/)?[a-z0-9-~][a-z0-9-._~]*$");

    private final RestClient http;

    @Autowired
    NpmClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = builder
            .baseUrl("https://registry.npmjs.org")
            .requestFactory(factory)
            .build();
    }

    /** Package-private factory for unit tests: overrides the base URL and read timeout. */
    static NpmClient forTesting(String baseUrl, int readTimeoutSeconds) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(readTimeoutSeconds));
        RestClient http = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .build();
        return new NpmClient(http);
    }

    /** Private constructor used by forTesting(). */
    private NpmClient(RestClient http) {
        this.http = http;
    }

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.NPM;
    }

    @Override
    @Cacheable("latestVersions")
    public Optional<String> latestVersion(String name) {
        if (!VALID_NAME.matcher(name).matches()) return Optional.empty();
        try {
            JsonNode node = http.get()
                .uri("/{name}/latest", name)
                .retrieve()
                .body(JsonNode.class);
            return Optional.ofNullable(node)
                .map(n -> n.path("version").asText(null));
        } catch (RestClientException e) {
            return Optional.empty();
        }
    }
}
