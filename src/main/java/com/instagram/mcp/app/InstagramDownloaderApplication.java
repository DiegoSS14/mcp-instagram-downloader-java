package com.instagram.mcp.app;

import com.instagram.mcp.infrastructure.mcp.InstagramDownloaderMcpServer;

public final class InstagramDownloaderApplication {

    private InstagramDownloaderApplication() {
    }

    public static void main(String[] args) {
        try (var server = new InstagramDownloaderMcpServer().start()) {
            Thread.currentThread().join();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
