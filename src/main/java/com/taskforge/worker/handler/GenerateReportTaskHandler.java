package com.taskforge.worker.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskforge.common.model.TaskType;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class GenerateReportTaskHandler implements TaskHandler {

    private final MinioClient minioClient;
    private final ObjectMapper objectMapper;

    @Value("${taskforge.minio.bucket:taskforge-artifacts}")
    private String bucket;

    @Override
    public TaskType getSupportedType() {
        return TaskType.GENERATE_REPORT;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        log.info("Generating processing report with input: {}", input);

        String executionId = UUID.fromString((String) input.get("executionId")).toString();
        String workspaceId = UUID.fromString((String) input.get("workspaceId")).toString();
        String artifactKey = "workspaces/" + workspaceId + "/reports/report-" + executionId + ".json";

        Map<String, Object> reportData = new HashMap<>();
        reportData.put("title", "TaskForge Workflow Execution Audit Report");
        reportData.put("executionId", executionId);
        reportData.put("generatedAt", Instant.now().toString());
        for (String key : java.util.List.of("totalAmount", "totalRows", "validRows", "invalidRows", "branch")) {
            if (input.containsKey(key)) reportData.put(key, input.get(key));
        }
        int size;
        try {
            byte[] bytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(reportData);
            size = bytes.length;
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(artifactKey)
                            .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                            .contentType("application/json")
                            .build()
            );
            log.info("Uploaded generated report to MinIO artifact: {}", artifactKey);
        } catch (Exception e) {
            throw new IllegalStateException("Report upload failed", e);
        }

        Map<String, Object> output = new HashMap<>(input);
        output.put("reportArtifactKey", artifactKey);
        output.put("reportUrl", "/api/v1/artifacts/" + artifactKey);
        output.put("generatedAt", Instant.now().toString());
        output.put("fileSizeKb", size / 1024.0);
        output.put("reportStatus", "READY");

        return output;
    }
}
