package com.instagram.mcp.infrastructure.csv;

import com.instagram.mcp.domain.InstagramPostData;

import java.nio.file.Path;

public interface MetadataCsvWriter {

    Path write(Path profileDirectory, InstagramPostData data);
}
