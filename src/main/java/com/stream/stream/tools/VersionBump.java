package com.stream.stream.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VersionBump {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern VERSION = Pattern.compile("^(\\d+)\\.(\\d+)");
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.of("Asia/Manila"));

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected the project directory");
        }
        bump(Path.of(args[0]), Instant.now());
    }

    static void bump(Path project, Instant now) throws IOException, InterruptedException {
        Path versionFile = project.resolve("src/main/resources/version.json");
        ObjectNode data = MAPPER.createObjectNode();
        if (Files.exists(versionFile)) {
            String contents = Files.readString(versionFile);
            if (!contents.isBlank()) {
                JsonNode parsed = MAPPER.readTree(contents);
                if (!(parsed instanceof ObjectNode)) {
                    throw new IllegalArgumentException("Version file must contain a JSON object");
                }
                data = (ObjectNode) parsed;
            }
        }

        String oldVersion = data.path("bump").path("version").asText("");
        Matcher match = VERSION.matcher(oldVersion);
        int major = 1;
        int minor = 0;
        if (match.find()) {
            major = Integer.parseInt(match.group(1));
            minor = Integer.parseInt(match.group(2));
        }
        minor = Math.addExact(minor, 1);
        if (minor > 99) {
            major = Math.addExact(major, 1);
            minor = 1;
        }

        String version = major + "." + minor + " " + TIMESTAMP.format(now);
        String hash = git(project, "rev-parse", "--short", "HEAD");
        String remote = git(project, "config", "--get", "remote.origin.url");
        if (remote.startsWith("git@")) {
            remote = "https://" + remote.substring(4).replaceFirst(":", "/");
        }
        if (remote.endsWith(".git")) {
            remote = remote.substring(0, remote.length() - 4);
        }
        String commitUrl = remote + "/commit/" + hash;

        ObjectNode bump = data.putObject("bump");
        bump.put("version", version);
        bump.put("lastCommit", commitUrl);
        Files.createDirectories(versionFile.getParent());
        Files.writeString(versionFile, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(data) + "\n");
        System.out.println("Version Bump: " + version);
        System.out.println("Commit URL: " + commitUrl);
    }

    private static String git(Path project, String... arguments) throws IOException, InterruptedException {
        String[] command = new String[arguments.length + 1];
        command[0] = "git";
        System.arraycopy(arguments, 0, command, 1, arguments.length);
        Process process = new ProcessBuilder(command).directory(project.toFile()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (process.waitFor() != 0 || output.isEmpty()) {
            throw new IOException("Git command failed: " + String.join(" ", command));
        }
        return output;
    }

//    */kjfkjwehoitwiqeuht3i
}
