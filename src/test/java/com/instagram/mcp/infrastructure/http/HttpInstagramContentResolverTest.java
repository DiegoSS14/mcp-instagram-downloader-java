package com.instagram.mcp.infrastructure.http;

import com.instagram.mcp.domain.InstagramPostData;
import org.junit.jupiter.api.Test;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import java.io.IOException;
import java.net.CookieHandler;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.Authenticator;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpInstagramContentResolverTest {

    @Test
    void resolvesProfileUrlAndExtractsMetadataFromPublicPage() {
        String profileHtml = """
                <html>
                  <head>
                    <meta property=\"og:title\" content=\"perfilpublico (@perfilpublico) • Instagram photos and videos\" />
                  </head>
                  <body>
                    <a href=\"/reel/ABC123/\">first video</a>
                  </body>
                </html>
                """;
        String contentHtml = """
                <html>
                  <head>
                    <meta property=\"og:title\" content=\"perfilpublico on Instagram: \"Public video\"\" />
                    <meta property=\"og:video\" content=\"https://cdn.instagram.test/video.mp4\" />
                  </head>
                  <body>
                    <script>
                      window.__additionalDataLoaded = {\"videoViewCount\":1234,\"edge_media_preview_like\":{\"count\":56},\"edge_media_to_parent_comment\":{\"count\":7}};
                      var data = {\"video_url\":\"https:\\/\\/cdn.instagram.test\\/video.mp4\"};
                    </script>
                  </body>
                </html>
                """;

        Map<URI, String> responses = new LinkedHashMap<>();
        responses.put(URI.create("https://www.instagram.com/perfilpublico/"), profileHtml);
        responses.put(URI.create("https://www.instagram.com/reel/ABC123/"), contentHtml);

        HttpInstagramContentResolver resolver = new HttpInstagramContentResolver(new MapBackedHttpClient(responses));
        InstagramPostData data = resolver.resolve(URI.create("https://www.instagram.com/perfilpublico/"));

        assertEquals("perfilpublico", data.profileName());
        assertEquals("https://www.instagram.com/reel/ABC123/", data.postUrl());
        assertEquals("https://cdn.instagram.test/video.mp4", data.videoUrl());
        assertEquals(1234L, data.viewCount());
        assertEquals(56L, data.likeCount());
        assertEquals(7L, data.commentCount());
        assertTrue(data.videoFileName().startsWith("perfilpublico-ABC123"));
    }

        @Test
        void resolvesVideoVersionsUrlFromReelHtml() {
                String contentHtml = """
                                <html>
                                    <head>
                                        <meta property=\"og:title\" content=\"perfilpublico on Instagram: \"Public video\"\" />
                                    </head>
                                    <body>
                                        <script>
                                            var data = {"video_versions":[{"url":"https:\\/\\/cdn.instagram.test\\/video.mp4?foo=bar\\u0026baz=qux"}],"like_count":56,"comment_count":7,"videoViewCount":1234};
                                        </script>
                                    </body>
                                </html>
                                """;

                Map<URI, String> responses = new LinkedHashMap<>();
                responses.put(URI.create("https://www.instagram.com/reel/ABC123/"), contentHtml);

                HttpInstagramContentResolver resolver = new HttpInstagramContentResolver(new MapBackedHttpClient(responses));
                InstagramPostData data = resolver.resolve(URI.create("https://www.instagram.com/reel/ABC123/"));

                assertEquals("https://cdn.instagram.test/video.mp4?foo=bar&baz=qux", data.videoUrl());
                assertEquals(1234L, data.viewCount());
                assertEquals(56L, data.likeCount());
                assertEquals(7L, data.commentCount());
        }

    private static final class MapBackedHttpClient extends HttpClient {

        private final Map<URI, String> responses;

        private MapBackedHttpClient(Map<URI, String> responses) {
            this.responses = responses;
        }

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
            String body = responses.get(request.uri());
            if (body == null) {
                throw new IllegalStateException("Missing fake response for " + request.uri());
            }
            @SuppressWarnings("unchecked")
            T castBody = (T) body;
            return new BasicHttpResponse<>(request, castBody, 200);
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
            return CompletableFuture.completedFuture(send(request, responseBodyHandler));
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler, HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            return sendAsync(request, responseBodyHandler);
        }

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            throw new UnsupportedOperationException();
        }

        @Override
        public SSLParameters sslParameters() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_1_1;
        }

        @Override
        public Optional<Executor> executor() {
            return Optional.empty();
        }
    }

    private static final class BasicHttpResponse<T> implements HttpResponse<T> {

        private final HttpRequest request;
        private final T body;
        private final int statusCode;

        private BasicHttpResponse(HttpRequest request, T body, int statusCode) {
            this.request = request;
            this.body = body;
            this.statusCode = statusCode;
        }

        @Override
        public int statusCode() {
            return statusCode;
        }

        @Override
        public HttpRequest request() {
            return request;
        }

        @Override
        public Optional<HttpResponse<T>> previousResponse() {
            return Optional.empty();
        }

        @Override
        public HttpHeaders headers() {
            return HttpHeaders.of(Map.of(), (left, right) -> true);
        }

        @Override
        public T body() {
            return body;
        }

        @Override
        public Optional<SSLSession> sslSession() {
            return Optional.empty();
        }

        @Override
        public URI uri() {
            return request.uri();
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_1_1;
        }
    }
}
