package com.example.depwatch.registry;

import com.example.depwatch.parser.Ecosystem;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Fetches the latest PyPI version from {@code https://pypi.org/pypi/{name}/json}.
 */
@Component
class PyPiClient implements RegistryClient {

    // PEP 508 normalized name: letters, digits, dots, dashes, underscores
    private static final Pattern VALID_NAME =
        Pattern.compile("^[A-Za-z0-9]([A-Za-z0-9._-]*[A-Za-z0-9])?$");

    private final RestClient http;

    PyPiClient(RestClient.Builder builder) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = builder
            .baseUrl("https://pypi.org")
            .requestFactory(factory)
            .build();
    }

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.PYPI;
    }

    @Override
    @Cacheable("latestVersions")
    public Optional<String> latestVersion(String name) {
        if (!VALID_NAME.matcher(name).matches()) return Optional.empty();
        try {
            JsonNode node = http.get()
                .uri("/pypi/{name}/json", name)
                .retrieve()
                .body(JsonNode.class);
            return Optional.ofNullable(node)
                .map(n -> n.path("info").path("version").asText(null));
        } catch (RestClientException e) {
            return Optional.empty();
        }
    }
}
