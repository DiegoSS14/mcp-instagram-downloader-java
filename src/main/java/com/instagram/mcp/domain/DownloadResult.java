package com.instagram.mcp.domain;

import java.nio.file.Path;

public record DownloadResult(Path profileDirectory, Path videoFile, Path csvFile, InstagramPostData postData) {

    public DownloadResult {
        if (profileDirectory == null || videoFile == null || csvFile == null || postData == null) {
            throw new IllegalArgumentException("DownloadResult fields must not be null");
        }
    }
}
