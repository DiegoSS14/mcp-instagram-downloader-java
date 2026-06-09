package com.instagram.mcp.application;

import com.instagram.mcp.domain.DownloadRequest;
import com.instagram.mcp.domain.DownloadResult;

public interface DownloadInstagramVideoUseCase {

    DownloadResult execute(DownloadRequest request);
}
