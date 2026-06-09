package com.instagram.mcp.domain;

public record InstagramPostData(
        String profileName,
        String postUrl,
        String videoUrl,
        String videoFileName,
        long viewCount,
        long likeCount,
        long commentCount) {

    public InstagramPostData {
        if (profileName == null || profileName.isBlank()) {
            throw new IllegalArgumentException("profileName must not be blank");
        }
        if (postUrl == null || postUrl.isBlank()) {
            throw new IllegalArgumentException("postUrl must not be blank");
        }
        if (videoUrl == null || videoUrl.isBlank()) {
            throw new IllegalArgumentException("videoUrl must not be blank");
        }
        if (videoFileName == null || videoFileName.isBlank()) {
            throw new IllegalArgumentException("videoFileName must not be blank");
        }
    }
}
