package com.taskforge.worker.config;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CloudinaryStorageTest {
    @Test void preservesWorkspacePathsAndRejectsTraversal() {
        String root = "workspaces/" + UUID.randomUUID();
        String upload = root + "/uploads/" + UUID.randomUUID() + "/input.csv";
        String report = root + "/reports/report-" + UUID.randomUUID() + ".json";
        assertEquals("taskforge/" + upload, CloudinaryStorage.publicId(upload));
        assertEquals("taskforge/" + report, CloudinaryStorage.publicId(report));
        assertThrows(IllegalArgumentException.class, () -> CloudinaryStorage.publicId(upload + "/../other"));
        assertThrows(IllegalArgumentException.class, () -> CloudinaryStorage.publicId(upload + "%2fother"));
        assertThrows(IllegalStateException.class, () -> new CloudinaryStorage("", "", "").open(report));
    }
}
