package com.stream.stream.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VersionBumpTest {
    private static final Instant NOW = Instant.parse("2026-12-18T02:54:35Z");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path project;
    Path versionFile;

    @BeforeEach
    void setUp() throws Exception {
        git("init", "--quiet");
        git("-c", "user.name=Test", "-c", "user.email=test@example.com",
                "commit", "--quiet", "--allow-empty", "-m", "initial");
        git("remote", "add", "origin", "git@github.com:example/project.git");
        versionFile = project.resolve("src/main/resources/version.json");
    }

    @Test
    void createsAndIncrementsVersionWithManilaTimeAndCommitUrl() throws Exception {
        VersionBump.bump(project, NOW);
        JsonNode first = MAPPER.readTree(versionFile.toFile());
        assertThat(first.path("bump").path("version").asText()).isEqualTo("1.1 2026-12-18 10:54:35");
        assertThat(first.path("bump").path("lastCommit").asText())
                .isEqualTo("https://github.com/example/project/commit/" + git("rev-parse", "--short", "HEAD"));

        VersionBump.bump(project, NOW);
        JsonNode second = MAPPER.readTree(versionFile.toFile());
        assertThat(second.path("bump").path("version").asText()).isEqualTo("1.2 2026-12-18 10:54:35");
    }

    @Test
    void rollsOverAndPreservesOtherMetadata() throws Exception {
        Files.createDirectories(versionFile.getParent());
        Files.writeString(versionFile, "{\"other\":\"kept\",\"bump\":{\"version\":\"1.99 old\"}}");
        git("remote", "set-url", "origin", "https://github.com/example/project.git");

        VersionBump.bump(project, NOW);

        JsonNode result = MAPPER.readTree(versionFile.toFile());
        assertThat(result.path("other").asText()).isEqualTo("kept");
        assertThat(result.path("bump").path("version").asText()).isEqualTo("2.1 2026-12-18 10:54:35");
        assertThat(result.path("bump").path("lastCommit").asText())
                .startsWith("https://github.com/example/project/commit/");
    }

    @Test
    void rejectsInvalidJsonWithoutOverwritingIt() throws Exception {
        Files.createDirectories(versionFile.getParent());
        Files.writeString(versionFile, "{invalid");

        assertThatThrownBy(() -> VersionBump.bump(project, NOW)).isInstanceOf(Exception.class);
        assertThat(Files.readString(versionFile)).isEqualTo("{invalid");
    }

    @Test
    void doesNotWriteVersionWhenOriginIsMissing() throws Exception {
        git("remote", "remove", "origin");

        assertThatThrownBy(() -> VersionBump.bump(project, NOW))
                .hasMessageContaining("git config --get remote.origin.url");
        assertThat(versionFile).doesNotExist();
    }

    private String git(String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        Process process = new ProcessBuilder(command).directory(project.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes()).trim();
        assertThat(process.waitFor()).as(output).isZero();
        return output;
    }
}
