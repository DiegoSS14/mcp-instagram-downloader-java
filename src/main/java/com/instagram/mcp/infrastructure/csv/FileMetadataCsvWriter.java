package com.instagram.mcp.infrastructure.csv;

import com.instagram.mcp.domain.InstagramPostData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class FileMetadataCsvWriter implements MetadataCsvWriter {

    @Override
    public Path write(Path profileDirectory, InstagramPostData data) {
        Path csvFile = profileDirectory.resolve("lista.csv");
        boolean fileExists = Files.exists(csvFile);
        boolean emptyFile = !fileExists || isEmpty(csvFile);
        String line = csvLine(data);
        try {
            if (emptyFile) {
                Files.writeString(csvFile, headerLine(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            Files.writeString(csvFile, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return csvFile;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write CSV file: " + csvFile, exception);
        }
    }

    private boolean isEmpty(Path csvFile) {
        try {
            return Files.size(csvFile) == 0L;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect CSV file: " + csvFile, exception);
        }
    }

    private String headerLine() {
        return "perfil,video_url,arquivo,visualizacoes,likes,comentarios\n";
    }

    private String csvLine(InstagramPostData data) {
        return String.join(",",
                escape(data.profileName()),
                escape(data.postUrl()),
                escape(data.videoFileName()),
                String.valueOf(data.viewCount()),
                String.valueOf(data.likeCount()),
                String.valueOf(data.commentCount())) + "\n";
    }

    private String escape(String value) {
        String escaped = value.replace("\"", "\"\"");
        return '"' + escaped + '"';
    }
}
