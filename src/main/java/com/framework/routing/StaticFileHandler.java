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

    /**
     * Attempts to resolve a URL path to a file inside publicDir.
     * Returns a Response object if found, or null if no matching file exists.
     */
    public Response serve(String requestPath) {
        try {
            // 1. Normalize and resolve target path
            Path baseDir = Path.of(publicDir).toAbsolutePath().normalize();
            String relativePath = requestPath.startsWith("/")
                ? requestPath.substring(1)
                : requestPath;
            Path targetPath = baseDir.resolve(relativePath).normalize();

            // 2. SECURITY CHECK: Prevent Directory Traversal Attack
            // Ensures requestPath didn't escape outside the public directory using ../
            if (!targetPath.startsWith(baseDir)) {
                return Response.error(403, "Access Denied");
            }

            // 3. Check if file exists and is a readable file (e.g., not a folder)
            if (!Files.isRegularFile(targetPath)) {
                return null; // File not found; let RouteRegistry issue a 404
            }

            // 4. Read bytes and construct Response
            byte[] fileBytes = Files.readAllBytes(targetPath);
            String mimeType = getMimeType(targetPath);

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", mimeType);
            headers.put("Cache-Control", "max-age=3600"); // Cache for 1 hour

            return new Response(200, mimeType, fileBytes, headers);
        } catch (Exception e) {
            return Response.error(500, "Static File Error: " + e.getMessage());
        }
    }

    /**
     * Determines the correct Content-Type header based on file extension.
     */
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
