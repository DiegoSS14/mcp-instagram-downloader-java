package com.instagram.mcp.infrastructure.http;

import com.instagram.mcp.domain.InstagramPostData;
import com.instagram.mcp.infrastructure.storage.Slugifier;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HttpInstagramContentResolver implements InstagramContentResolver {

    private static final Pattern PROFILE_LINK_PATTERN = Pattern.compile("href=\"(/(?:p|reel|tv)/[^\"]+/?)\"");
    private static final Pattern OG_TITLE_PATTERN = Pattern.compile("^(.*?)\\s+on Instagram:.*$");
    private static final Pattern SHORTCODE_PATTERN = Pattern.compile("/(?:p|reel|tv)/([^/?#]+)/?");
    private static final List<Pattern> VIDEO_URL_PATTERNS = List.of(
            Pattern.compile("\\\"video_versions\\\":\\[\\{.*?\\\"url\\\":\\\"(https:\\\\/\\\\/[^\\\"]+?\\.mp4[^\\\"]*)\\\"", Pattern.DOTALL),
            Pattern.compile("\\\"video_url\\\":\\\"([^\\\"]+)\\\""),
            Pattern.compile("<meta property=\\\"og:video\\\" content=\\\"([^\\\"]+)\\\""),
            Pattern.compile("<meta property=\\\"og:video:url\\\" content=\\\"([^\\\"]+)\\\"")
    );
    private static final List<Pattern> VIEW_PATTERNS = List.of(
            Pattern.compile("\\\"videoViewCount\\\":(\\d+)"),
            Pattern.compile("\\\"play_count\\\":(\\d+)"),
            Pattern.compile("\\\"view_count\\\":(\\d+)")
    );
    private static final List<Pattern> LIKE_PATTERNS = List.of(
            Pattern.compile("\\\"edge_media_preview_like\\\":\\{\\\"count\\\":(\\d+)") ,
            Pattern.compile("\\\"like_count\\\":(\\d+)")
    );
    private static final List<Pattern> COMMENT_PATTERNS = List.of(
            Pattern.compile("\\\"edge_media_to_parent_comment\\\":\\{\\\"count\\\":(\\d+)") ,
            Pattern.compile("\\\"comment_count\\\":(\\d+)")
    );

    private final HttpClient httpClient;

    public HttpInstagramContentResolver() {
        this(HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build());
    }

    public HttpInstagramContentResolver(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public InstagramPostData resolve(URI sourceUrl) {
        validateInstagramUrl(sourceUrl);
        String html = fetchHtml(sourceUrl);
        String contentUrl = isProfileUrl(sourceUrl) ? findFirstContentUrl(sourceUrl, html) : sourceUrl.toString();
        String contentHtml = isProfileUrl(sourceUrl) ? fetchHtml(URI.create(contentUrl)) : html;
        Document document = Jsoup.parse(contentHtml, contentUrl);

        String profileName = extractProfileName(document)
                .orElseGet(() -> profileNameFromProfileUrl(sourceUrl).orElse("instagram-profile"));
        String normalizedProfileName = Slugifier.slugify(profileName);
        String finalVideoUrl = extractFirstMatching(contentHtml, VIDEO_URL_PATTERNS)
            .map(this::unescapeInstagramValue)
                .orElseThrow(() -> new IllegalStateException("Unable to locate a downloadable video URL on the Instagram page"));
        String shortcode = extractShortcode(contentUrl).orElse("video");
        long views = extractLong(contentHtml, VIEW_PATTERNS).orElse(0L);
        long likes = extractLong(contentHtml, LIKE_PATTERNS).orElse(0L);
        long comments = extractLong(contentHtml, COMMENT_PATTERNS).orElse(0L);
        return new InstagramPostData(
                normalizedProfileName,
                contentUrl,
                finalVideoUrl.replace("\\/", "/"),
                buildVideoFileName(normalizedProfileName, shortcode, finalVideoUrl),
                views,
                likes,
                comments);
    }

    private void validateInstagramUrl(URI sourceUrl) {
        String host = Optional.ofNullable(sourceUrl.getHost()).orElse("");
        if (!host.contains("instagram.com")) {
            throw new IllegalArgumentException("Only public Instagram URLs are supported");
        }
    }

    private boolean isProfileUrl(URI sourceUrl) {
        String path = Optional.ofNullable(sourceUrl.getPath()).orElse("");
        return !path.contains("/p/") && !path.contains("/reel/") && !path.contains("/tv/");
    }

    private String fetchHtml(URI url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofSeconds(25))
                    .header("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36")
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Failed to fetch Instagram page. HTTP " + response.statusCode());
            }
            return response.body();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to fetch Instagram page: " + url, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Instagram request interrupted", exception);
        }
    }

    private String findFirstContentUrl(URI profileUrl, String html) {
        Matcher matcher = PROFILE_LINK_PATTERN.matcher(html);
        while (matcher.find()) {
            String href = matcher.group(1);
            if (href.contains("/p/") || href.contains("/reel/") || href.contains("/tv/")) {
                return profileUrl.resolve(href).toString();
            }
        }
        throw new IllegalStateException("Unable to find a public video post on the profile page");
    }

    private Optional<String> extractProfileName(Document document) {
        return Optional.ofNullable(document.selectFirst("meta[property=og:title]"))
                .map(element -> element.attr("content"))
                .flatMap(this::profileNameFromOgTitle);
    }

    private Optional<String> profileNameFromOgTitle(String value) {
        Matcher matcher = OG_TITLE_PATTERN.matcher(value);
        if (matcher.matches()) {
            return Optional.of(matcher.group(1));
        }
        return Optional.empty();
    }

    private Optional<String> profileNameFromProfileUrl(URI profileUrl) {
        String path = Optional.ofNullable(profileUrl.getPath()).orElse("");
        String[] parts = path.split("/");
        for (String part : parts) {
            if (!part.isBlank() && !part.equals("p") && !part.equals("reel") && !part.equals("tv")) {
                return Optional.of(part);
            }
        }
        return Optional.empty();
    }

    private Optional<String> extractShortcode(String url) {
        Matcher matcher = SHORTCODE_PATTERN.matcher(url);
        if (matcher.find()) {
            return Optional.of(matcher.group(1));
        }
        return Optional.empty();
    }

    private Optional<String> extractFirstMatching(String html, List<Pattern> patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(html);
            if (matcher.find()) {
                return Optional.of(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    private String unescapeInstagramValue(String value) {
        String normalized = value.replace("\\/", "/");
        StringBuilder builder = new StringBuilder(normalized.length());
        for (int index = 0; index < normalized.length(); ) {
            char current = normalized.charAt(index);
            if (current == '\\' && index + 5 < normalized.length() && normalized.charAt(index + 1) == 'u') {
                String hex = normalized.substring(index + 2, index + 6);
                try {
                    builder.append((char) Integer.parseInt(hex, 16));
                    index += 6;
                    continue;
                } catch (NumberFormatException ignored) {
                    // Fall through and keep the original characters.
                }
            }
            builder.append(current);
            index++;
        }
        return builder.toString();
    }

    private Optional<Long> extractLong(String html, List<Pattern> patterns) {
        return extractFirstMatching(html, patterns).map(Long::parseLong);
    }

    private String buildVideoFileName(String profileName, String shortcode, String videoUrl) {
        String cleanVideoUrl = videoUrl.split("[?#]", 2)[0];
        String extension = cleanVideoUrl.contains(".") ? cleanVideoUrl.substring(cleanVideoUrl.lastIndexOf('.')) : ".mp4";
        String safeShortcode = shortcode.replaceAll("[^a-zA-Z0-9_-]", "-");
        return Slugifier.slugify(profileName) + "-" + safeShortcode + extension;
    }
}
