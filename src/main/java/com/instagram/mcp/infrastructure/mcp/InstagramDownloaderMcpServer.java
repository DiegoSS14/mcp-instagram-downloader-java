package com.instagram.mcp.infrastructure.mcp;

import com.instagram.mcp.application.DownloadInstagramVideoService;
import com.instagram.mcp.application.DownloadInstagramVideoUseCase;
import com.instagram.mcp.domain.DownloadRequest;
import com.instagram.mcp.domain.DownloadResult;
import com.instagram.mcp.infrastructure.csv.FileMetadataCsvWriter;
import com.instagram.mcp.infrastructure.csv.MetadataCsvWriter;
import com.instagram.mcp.infrastructure.http.HttpInstagramContentResolver;
import com.instagram.mcp.infrastructure.http.InstagramContentResolver;
import com.instagram.mcp.infrastructure.storage.FilesystemVideoStorageGateway;
import com.instagram.mcp.infrastructure.storage.VideoStorageGateway;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class InstagramDownloaderMcpServer implements AutoCloseable {

    private final McpSyncServer server;

    public InstagramDownloaderMcpServer() {
        InstagramContentResolver contentResolver = new HttpInstagramContentResolver();
        VideoStorageGateway videoStorageGateway = new FilesystemVideoStorageGateway(Path.of("resources", "videos"));
        MetadataCsvWriter metadataCsvWriter = new FileMetadataCsvWriter();
        DownloadInstagramVideoUseCase useCase = new DownloadInstagramVideoService(contentResolver, videoStorageGateway, metadataCsvWriter);

        var transportProvider = new StdioServerTransportProvider(McpJsonDefaults.getMapper());
        Tool tool = Tool.builder("download-instagram-video", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "url", Map.of(
                                        "type", "string",
                                        "description", "URL pública do vídeo ou do perfil do Instagram"
                                )
                        ),
                        "required", List.of("url")))
                .description("Baixa um vídeo público do Instagram pela URL do vídeo ou do perfil, salva o MP4 e grava lista.csv com visualizações, likes e comentários.")
                .build();

        this.server = McpServer.sync(transportProvider)
                .serverInfo("instagram-downloader-mcp", "1.0.0")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(true).build())
                .toolCall(tool, (exchange, request) -> {
                    Object urlValue = request.arguments().get("url");
                    if (!(urlValue instanceof String urlText) || urlText.isBlank()) {
                        return errorResult("O campo 'url' é obrigatório e deve ser uma string não vazia.");
                    }
                    try {
                        DownloadResult result = useCase.execute(new DownloadRequest(java.net.URI.create(urlText)));
                        String message = String.format(
                                "Vídeo baixado com sucesso.%nPerfil: %s%nArquivo: %s%nCSV: %s%nVisualizações: %d%nLikes: %d%nComentários: %d",
                                result.postData().profileName(),
                                result.videoFile(),
                                result.csvFile(),
                                result.postData().viewCount(),
                                result.postData().likeCount(),
                                result.postData().commentCount());
                        return CallToolResult.builder()
                                .content(List.of(TextContent.builder(message).build()))
                                .build();
                    } catch (RuntimeException exception) {
                        return errorResult(exception.getMessage());
                    }
                })
                .build();
    }

    public InstagramDownloaderMcpServer start() {
        return this;
    }

    @Override
    public void close() {
        server.close();
    }

    private CallToolResult errorResult(String message) {
        return CallToolResult.builder()
                .content(List.of(TextContent.builder(message == null ? "Falha inesperada ao baixar o vídeo." : message).build()))
                .isError(true)
                .build();
    }
}
