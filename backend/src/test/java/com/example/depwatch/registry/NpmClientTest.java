package com.example.depwatch.registry;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.*;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests NpmClient in isolation using WireMock.
 *
 * Note: @Cacheable only works through a Spring proxy, so we instantiate NpmClient directly here
 * and test the HTTP behaviour without the cache layer. Cache behaviour is covered by the
 * integration tests where the full Spring context is running.
 */
class NpmClientTest {

    private static WireMockServer wiremock;
    private NpmClient client;

    @BeforeAll
    static void startWireMock() {
        wiremock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wiremock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wiremock.stop();
    }

    @BeforeEach
    void setUp() {
        wiremock.resetAll();
        // Point the client's base URL at WireMock; use a 1s read timeout so the timeout test is fast
        client = NpmClient.forTesting(wiremock.baseUrl(), 1);
    }

    @Test
    void returnsLatestVersion() {
        wiremock.stubFor(get(urlEqualTo("/react/latest"))
            .willReturn(okJson("{\"version\":\"18.2.0\"}")));

        Optional<String> result = client.latestVersion("react");
        assertThat(result).contains("18.2.0");
    }

    @Test
    void returnsEmptyOn404() {
        wiremock.stubFor(get(urlEqualTo("/nonexistent/latest"))
            .willReturn(aResponse().withStatus(404)));

        assertThat(client.latestVersion("nonexistent")).isEmpty();
    }

    @Test
    void returnsEmptyOnTimeout() {
        // Delay longer than the 1s read timeout set in forTesting()
        wiremock.stubFor(get(urlEqualTo("/slow/latest"))
            .willReturn(aResponse().withFixedDelay(3_000).withStatus(200)));

        assertThat(client.latestVersion("slow")).isEmpty();
    }

    @Test
    void rejectsInvalidPackageName() {
        // Validation rejects the name before making any HTTP request
        assertThat(client.latestVersion("../etc/passwd")).isEmpty();
        wiremock.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void returnsEmptyOnServerError() {
        wiremock.stubFor(get(urlEqualTo("/react/latest"))
            .willReturn(aResponse().withStatus(500)));

        assertThat(client.latestVersion("react")).isEmpty();
    }
}
