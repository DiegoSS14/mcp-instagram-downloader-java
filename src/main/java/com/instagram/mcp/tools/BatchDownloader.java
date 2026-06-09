package com.instagram.mcp.tools;

import com.instagram.mcp.application.DownloadInstagramVideoService;
import com.instagram.mcp.domain.DownloadRequest;
import com.instagram.mcp.infrastructure.csv.FileMetadataCsvWriter;
import com.instagram.mcp.infrastructure.http.HttpInstagramContentResolver;
import com.instagram.mcp.infrastructure.storage.FilesystemVideoStorageGateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Simple batch downloader for public Instagram profiles.
 * Usage: java -cp target/instagram-downloader-mcp-1.0.0.jar com.instagram.mcp.tools.BatchDownloader renato_cariani 5
 */
public final class BatchDownloader {

    private static final Pattern PROFILE_LINK_PATTERN = Pattern.compile("href=\"(/(?:p|reel|tv)/[^\"]+/?)\"");

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: BatchDownloader <username> <count>");
            System.exit(2);
        }
        String username = args[0];
        int count = Integer.parseInt(args[1]);

        URI profileUri = URI.create("https://www.instagram.com/" + username + "/");

        HttpClient httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        String profileHtml = fetchHtml(httpClient, profileUri);
        Set<String> postUrls = extractPostUrls(profileHtml, profileUri, count);

        if (postUrls.isEmpty()) {
            System.err.println("No public posts found for profile " + username);
            System.exit(1);
        }

        var resolver = new HttpInstagramContentResolver();
        var storage = new FilesystemVideoStorageGateway(Path.of("resources", "videos"));
        var csvWriter = new FileMetadataCsvWriter();
        var service = new DownloadInstagramVideoService(resolver, storage, csvWriter);

        int i = 0;
        for (String post : postUrls) {
            i++;
            System.out.printf("[%d/%d] Downloading %s%n", i, postUrls.size(), post);
            try {
                service.execute(new DownloadRequest(URI.create(post)));
                System.out.printf("Downloaded: %s%n", post);
            } catch (Exception ex) {
                System.err.printf("Failed to download %s: %s%n", post, ex.getMessage());
            }
        }
        System.out.println("Batch completed.");
    }

    private static String fetchHtml(HttpClient httpClient, URI url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofSeconds(25))
                    .header("User-Agent", "Mozilla/5.0 (X11; Linux x86_64)")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Failed to fetch profile page. HTTP " + response.statusCode());
            }
            return response.body();
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException("Unable to fetch Instagram profile page", e);
        }
    }

    private static Set<String> extractPostUrls(String html, URI baseUri, int max) {
        Matcher matcher = PROFILE_LINK_PATTERN.matcher(html);
        Set<String> urls = new LinkedHashSet<>();
        while (matcher.find() && urls.size() < max) {
            String href = matcher.group(1);
            if (href != null && !href.isBlank()) {
                URI resolved = baseUri.resolve(href);
                urls.add(resolved.toString());
            }
        }
        return urls;
    }
}
