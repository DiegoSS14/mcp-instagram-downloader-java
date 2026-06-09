package com.instagram.mcp.domain;

import java.net.URI;

public record DownloadRequest(URI sourceUrl) {

    public DownloadRequest {
        if (sourceUrl == null) {
            throw new IllegalArgumentException("sourceUrl must not be null");
        }
    }
}
