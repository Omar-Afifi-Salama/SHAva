package com.framework.routing;

import com.framework.http.Response;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class StaticFileHandler {

    private final String publicDir;
    private static final String DEFAULT_MIME_TYPE = "application/octet-stream";

    public StaticFileHandler(String publicDir) {
        this.publicDir = publicDir;
    }

    // resolves to a file in publicDir; null = not found
    public Response serve(String requestPath) {
        try {
            Path baseDir = Path.of(publicDir).toAbsolutePath().normalize();
            String relativePath = requestPath.startsWith("/")
                ? requestPath.substring(1)
                : requestPath;
            Path targetPath = baseDir.resolve(relativePath).normalize();

            // traversal guard
            if (!targetPath.startsWith(baseDir)) {
                return Response.error(403, "Access Denied");
            }

            if (!Files.isRegularFile(targetPath)) {
                return null;
            }

            byte[] fileBytes = Files.readAllBytes(targetPath);
            String mimeType = getMimeType(targetPath);

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", mimeType);
            headers.put("Cache-Control", "max-age=3600");

            return new Response(200, mimeType, fileBytes, headers);
        } catch (Exception e) {
            return Response.error(500, "Static File Error: " + e.getMessage());
        }
    }

    // mime type from file extension
    private String getMimeType(Path filePath) {
        if (filePath == null) {
            throw new NullPointerException("filePath cannot be null");
        }

        try {
            String mimeType = Files.probeContentType(filePath);
            if (mimeType == null) {
                return DEFAULT_MIME_TYPE;
            }
            return mimeType;
        } catch (IOException e) {
            return DEFAULT_MIME_TYPE;
        }
    }
}
