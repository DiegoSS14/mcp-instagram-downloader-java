package com.instagram.mcp.infrastructure.storage;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

public final class FilesystemVideoStorageGateway implements VideoStorageGateway {

    private final Path rootDirectory;
    private final HttpClient httpClient;

    public FilesystemVideoStorageGateway(Path rootDirectory) {
        this(rootDirectory, HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20)).build());
    }

    public FilesystemVideoStorageGateway(Path rootDirectory, HttpClient httpClient) {
        this.rootDirectory = rootDirectory;
        this.httpClient = httpClient;
    }

    @Override
    public Path profileDirectory(String profileName) {
        Path directory = rootDirectory.resolve(Slugifier.slugify(profileName));
        try {
            Files.createDirectories(directory);
            return directory;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to create profile directory: " + directory, exception);
        }
    }

    @Override
    public Path downloadVideo(String videoUrl, Path profileDirectory, String fileName) {
        Path videoFile = profileDirectory.resolve(fileName);
        HttpRequest request = HttpRequest.newBuilder(URI.create(videoUrl))
                .timeout(Duration.ofMinutes(2))
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Failed to download video. HTTP " + response.statusCode());
            }
            try (InputStream inputStream = response.body()) {
                Files.copy(inputStream, videoFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return videoFile;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to download video from " + videoUrl, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Video download interrupted", exception);
        }
    }

    @Override
    public URI toUri(Path path) {
        return path.toUri();
    }
}
