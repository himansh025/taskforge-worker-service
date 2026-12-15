package com.taskforge.worker.handler;

import com.taskforge.common.model.TaskType;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import org.apache.commons.csv.CSVFormat;
import java.io.Reader;
import java.math.BigDecimal;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class CsvValidateTaskHandler implements TaskHandler {

    private final MinioClient minioClient;

    @Value("${taskforge.minio.bucket:taskforge-artifacts}")
    private String bucket;

    @Override
    public TaskType getSupportedType() {
        return TaskType.CSV_VALIDATE;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) throws Exception {
        String key = (String) input.getOrDefault("artifactKey", input.get("sourceArtifactKey"));
        String prefix = "workspaces/" + UUID.fromString((String) input.get("workspaceId")) + "/uploads/";
        if (key == null || !key.startsWith(prefix) || key.contains("..")) {
            throw new IllegalArgumentException("Expected a CSV upload in the execution workspace");
        }
        try (InputStream stream = minioClient.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build());
             Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8.newDecoder())) {
            return validate(reader, key, input);
        }
    }

    static Map<String, Object> validate(Reader reader, String key, Map<String, Object> input) throws Exception {
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
                .setTrim(true).setIgnoreHeaderCase(true).setAllowDuplicateHeaderNames(false).build();
        try (var csv = format.parse(reader)) {
            var columns = csv.getHeaderNames();
            var headers = csv.getHeaderMap();
            Object configured = input.get("requiredColumns");
            if (configured instanceof String names && !names.isBlank()) {
                configured = Arrays.stream(names.split(",")).map(String::trim).toList();
            }
            if (configured instanceof List<?> required) {
                for (Object name : required) {
                    if (!headers.containsKey(name)) throw new IllegalArgumentException("Missing column: " + name);
                }
            }
            String amount = input.getOrDefault("amountColumn", headers.containsKey("amount") ? "amount" : "total").toString();
            if (!headers.containsKey(amount)) throw new IllegalArgumentException("Missing amount column");
            BigDecimal total = BigDecimal.ZERO;
            int valid = 0, invalid = 0;
            for (var row : csv) {
                if (!row.isConsistent()) {
                    invalid++;
                    continue;
                }
                String value = row.get(amount);
                if (!value.matches("[+-]?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:[.][0-9]+)?")) {
                    invalid++;
                    continue;
                }
                total = total.add(new BigDecimal(value.replace(",", "")));
                valid++;
            }
            if (valid == 0) throw new IllegalArgumentException("No valid amount rows");
            return Map.of("status", "VALIDATED", "totalRows", valid + invalid, "validRows", valid,
                    "invalidRows", invalid, "totalAmount", total, "artifactKey", key, "columns", columns);
        }
    }
}
