package com.example.depwatch.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProjectIntegrationTest {

    static PostgreSQLContainer<?> postgres;

    @BeforeAll
    static void startContainers() {
        Assumptions.assumeTrue(
            DockerClientFactory.instance().isDockerAvailable(),
            "Docker is not available – skipping integration tests"
        );
        postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("depwatch")
            .withUsername("depwatch")
            .withPassword("depwatch");
        postgres.start();
    }

    @AfterAll
    static void stopContainers() {
        if (postgres != null && postgres.isRunning()) {
            postgres.stop();
        }
    }

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry reg) {
        // These suppliers are called lazily after @BeforeAll, so postgres will be started by then.
        reg.add("spring.datasource.url", () -> postgres.getJdbcUrl());
        reg.add("spring.datasource.username", () -> postgres.getUsername());
        reg.add("spring.datasource.password", () -> postgres.getPassword());
        reg.add("app.jwt.secret", () -> "test-secret-that-is-at-least-32-bytes-long!!");
        reg.add("app.cors.allowed-origin", () -> "http://localhost:5173");
    }

    @Autowired MockMvc mvc;

    // --- Auth tests ---

    @Test
    void registerThenLoginReturnsToken() throws Exception {
        register("alice@example.com", "password123");

        MvcResult result = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"alice@example.com\",\"password\":\"password123\"}"))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(result.getResponse().getContentAsString()).contains("token");
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mvc.perform(get("/api/projects"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void oversizedUploadIsRejected() throws Exception {
        String token = registerAndLogin("bigfile@example.com", "password123");
        // Create a >1MB payload
        byte[] big = new byte[1_200_000];
        MockMultipartFile file = new MockMultipartFile("file", "package.json",
            MediaType.APPLICATION_JSON_VALUE, big);

        mvc.perform(multipart("/api/projects")
                .file(file)
                .param("projectName", "test")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().is4xxClientError());
    }

    @Test
    void userBCannotReadUserAProject() throws Exception {
        // User A creates a project
        String tokenA = registerAndLogin("userA@example.com", "password123");
        // Upload a minimal package.json for user A
        MockMultipartFile file = new MockMultipartFile("file", "package.json",
            MediaType.APPLICATION_JSON_VALUE, "{\"dependencies\":{}}".getBytes());
        MvcResult createResult = mvc.perform(multipart("/api/projects")
                .file(file)
                .param("projectName", "project-a")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isCreated())
            .andReturn();
        String body = createResult.getResponse().getContentAsString();
        // Extract ID with a simple string parse (avoid JSON lib dependency in test)
        long projectId = extractId(body);

        // User B tries to access it
        String tokenB = registerAndLogin("userB@example.com", "password123");
        mvc.perform(get("/api/projects/" + projectId + "/dependencies")
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());
    }

    // --- Helpers ---

    private void register(String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private String registerAndLogin(String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));

        MvcResult r = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn();
        String body = r.getResponse().getContentAsString();
        // {"token":"<jwt>"}
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private long extractId(String json) {
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }
}
