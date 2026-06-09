package com.instagram.mcp.application;

import com.instagram.mcp.domain.DownloadRequest;
import com.instagram.mcp.domain.DownloadResult;
import com.instagram.mcp.domain.InstagramPostData;
import com.instagram.mcp.infrastructure.csv.MetadataCsvWriter;
import com.instagram.mcp.infrastructure.http.InstagramContentResolver;
import com.instagram.mcp.infrastructure.storage.VideoStorageGateway;

import java.nio.file.Path;

public final class DownloadInstagramVideoService implements DownloadInstagramVideoUseCase {

    private final InstagramContentResolver contentResolver;
    private final VideoStorageGateway videoStorageGateway;
    private final MetadataCsvWriter metadataCsvWriter;

    public DownloadInstagramVideoService(
            InstagramContentResolver contentResolver,
            VideoStorageGateway videoStorageGateway,
            MetadataCsvWriter metadataCsvWriter) {
        this.contentResolver = contentResolver;
        this.videoStorageGateway = videoStorageGateway;
        this.metadataCsvWriter = metadataCsvWriter;
    }

    @Override
    public DownloadResult execute(DownloadRequest request) {
        InstagramPostData postData = contentResolver.resolve(request.sourceUrl());
        Path profileDirectory = videoStorageGateway.profileDirectory(postData.profileName());
        Path videoFile = videoStorageGateway.downloadVideo(postData.videoUrl(), profileDirectory, postData.videoFileName());
        Path csvFile = metadataCsvWriter.write(profileDirectory, postData);
        return new DownloadResult(profileDirectory, videoFile, csvFile, postData);
    }
}
