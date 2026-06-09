package com.instagram.mcp.application;

import com.instagram.mcp.domain.DownloadRequest;
import com.instagram.mcp.domain.DownloadResult;
import com.instagram.mcp.domain.InstagramPostData;
import com.instagram.mcp.infrastructure.csv.FileMetadataCsvWriter;
import com.instagram.mcp.infrastructure.csv.MetadataCsvWriter;
import com.instagram.mcp.infrastructure.http.InstagramContentResolver;
import com.instagram.mcp.infrastructure.storage.VideoStorageGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DownloadInstagramVideoServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void downloadsVideoAndWritesCsvIntoProfileFolder() throws Exception {
        InstagramPostData data = new InstagramPostData(
                "perfilpublico",
                "https://www.instagram.com/reel/ABC123/",
                "https://cdn.instagram.test/video.mp4",
                "perfilpublico-ABC123.mp4",
                1234,
                56,
                7);

        InstagramContentResolver resolver = sourceUrl -> data;
        VideoStorageGateway storageGateway = new FakeVideoStorageGateway(tempDir);
        MetadataCsvWriter csvWriter = new FileMetadataCsvWriter();
        DownloadInstagramVideoUseCase useCase = new DownloadInstagramVideoService(resolver, storageGateway, csvWriter);

        DownloadResult result = useCase.execute(new DownloadRequest(URI.create("https://www.instagram.com/perfilpublico/")));

        Path expectedDirectory = tempDir.resolve("perfilpublico");
        Path expectedVideo = expectedDirectory.resolve("perfilpublico-ABC123.mp4");
        Path expectedCsv = expectedDirectory.resolve("lista.csv");

        assertEquals(expectedDirectory, result.profileDirectory());
        assertEquals(expectedVideo, result.videoFile());
        assertEquals(expectedCsv, result.csvFile());
        assertTrue(Files.exists(expectedVideo));
        assertTrue(Files.exists(expectedCsv));

        List<String> csvLines = Files.readAllLines(expectedCsv, StandardCharsets.UTF_8);
        assertEquals("perfil,video_url,arquivo,visualizacoes,likes,comentarios", csvLines.get(0));
        assertEquals("\"perfilpublico\",\"https://www.instagram.com/reel/ABC123/\",\"perfilpublico-ABC123.mp4\",1234,56,7", csvLines.get(1));
    }

    private static final class FakeVideoStorageGateway implements VideoStorageGateway {

        private final Path root;

        private FakeVideoStorageGateway(Path root) {
            this.root = root;
        }

        @Override
        public Path profileDirectory(String profileName) {
            Path directory = root.resolve(profileName);
            try {
                Files.createDirectories(directory);
                return directory;
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public Path downloadVideo(String videoUrl, Path profileDirectory, String fileName) {
            Path file = profileDirectory.resolve(fileName);
            try {
                Files.writeString(file, "fake-video", StandardCharsets.UTF_8);
                return file;
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public URI toUri(Path path) {
            return path.toUri();
        }
    }
}
