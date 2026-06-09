package com.instagram.mcp.infrastructure.storage;

import java.net.URI;
import java.nio.file.Path;

public interface VideoStorageGateway {

    Path profileDirectory(String profileName);

    Path downloadVideo(String videoUrl, Path profileDirectory, String fileName);

    URI toUri(Path path);
}
