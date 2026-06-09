package com.instagram.mcp.infrastructure.csv;

import com.instagram.mcp.domain.InstagramPostData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileMetadataCsvWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void escapesCsvValuesAndAppendsRows() throws Exception {
        InstagramPostData data = new InstagramPostData(
                "perfil,com,virgula",
                "https://www.instagram.com/reel/ABC123/",
                "https://cdn.instagram.test/video.mp4",
                "arquivo\"1.mp4",
                1,
                2,
                3);

        FileMetadataCsvWriter writer = new FileMetadataCsvWriter();
        Path csvFile = writer.write(tempDir, data);
        writer.write(tempDir, data);

        List<String> lines = Files.readAllLines(csvFile, StandardCharsets.UTF_8);
        assertEquals("perfil,video_url,arquivo,visualizacoes,likes,comentarios", lines.get(0));
        assertEquals("\"perfil,com,virgula\",\"https://www.instagram.com/reel/ABC123/\",\"arquivo\"\"1.mp4\",1,2,3", lines.get(1));
        assertEquals("\"perfil,com,virgula\",\"https://www.instagram.com/reel/ABC123/\",\"arquivo\"\"1.mp4\",1,2,3", lines.get(2));
    }
}
