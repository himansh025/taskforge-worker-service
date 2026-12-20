package com.taskforge.worker.config;

import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Map;

@Component
public class CloudinaryStorage {
    private final Cloudinary client;

    public CloudinaryStorage(@Value("${CLOUDINARY_CLOUD_NAME:}") String cloud,
                             @Value("${CLOUDINARY_API_KEY:}") String key,
                             @Value("${CLOUDINARY_API_SECRET:}") String secret) {
        client = cloud.isBlank() || key.isBlank() || secret.isBlank() ? null :
                new Cloudinary(Map.of("cloud_name", cloud, "api_key", key,
                        "api_secret", secret, "secure", true, "timeout", 15000));
    }

    private Cloudinary configured() {
        if (client == null) throw new IllegalStateException("Cloudinary is not configured");
        return client;
    }

    static String publicId(String key) {
        if (!key.matches("workspaces/[a-f0-9-]{36}/(uploads/[a-f0-9-]{36}/[A-Za-z0-9_.-]{1,100}|reports/report-[a-f0-9-]{36}[.]json)")
                || key.contains("..")) {
            throw new IllegalArgumentException("Invalid artifact key");
        }
        return "taskforge/" + key;
    }

    public void put(String key, byte[] bytes) throws IOException {
        String id = publicId(key);
        var result = configured().uploader().upload(bytes, Map.of("public_id", id,
                "resource_type", "raw", "type", "authenticated", "overwrite", true, "invalidate", true));
        if (!id.equals(result.get("public_id"))) throw new IOException("Unexpected artifact ID");
    }

    public InputStream open(String key) throws IOException {
        String id = publicId(key);
        String url = configured().url().resourceType("raw").type("authenticated")
                .secure(true).signed(true).generate(id);
        var connection = URI.create(url).toURL().openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(15000);
        return connection.getInputStream();
    }

    public boolean healthy() throws Exception {
        return "ok".equals(configured().api().ping(Map.of()).get("status"));
    }
}
