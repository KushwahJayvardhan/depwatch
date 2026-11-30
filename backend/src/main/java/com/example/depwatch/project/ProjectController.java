package com.example.depwatch.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    // Allowlist of accepted manifest filenames
    private static final Set<String> ALLOWED_FILENAMES =
        Set.of("package.json", "pom.xml", "requirements.txt");

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse upload(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam @NotBlank @Size(max = 100) String projectName,
        @RequestParam MultipartFile file
    ) {
        validateFile(file);
        return projectService.createAndScan(userId(jwt), projectName, file);
    }

    @GetMapping
    public List<ProjectResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return projectService.listProjects(userId(jwt));
    }

    @GetMapping("/{id}/dependencies")
    public List<DependencyResponse> dependencies(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long id,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Boolean vulnerable
    ) {
        return projectService.getDependencies(userId(jwt), id, status, vulnerable);
    }

    @PostMapping("/{id}/rescan")
    public ProjectResponse rescan(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long id
    ) {
        return projectService.rescan(userId(jwt), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable Long id
    ) {
        projectService.delete(userId(jwt), id);
    }

    // --- helpers ---

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST, "File is required");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !ALLOWED_FILENAMES.contains(filename.toLowerCase())) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported file. Accepted: " + String.join(", ", ALLOWED_FILENAMES));
        }
    }
}
