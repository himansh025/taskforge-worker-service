package com.taskforge.worker.handler;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Map;
import java.io.StringReader;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.MinioClient;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.util.ReflectionTestUtils;

class HandlersTest {
    @Test void parsesSignedAndQuotedValues() throws Exception {
        var rows = new StringReader("name,amount\n\"A,B\",\"5,000\"\nB,-50\nC,0\nD,invalid\nE,23oops\n");
        var result = CsvValidateTaskHandler.validate(rows, "key", Map.of());
        assertEquals("4950", result.get("totalAmount").toString());
        assertEquals(3, result.get("validRows"));
        assertEquals(2, result.get("invalidRows"));
    }

    @Test void preservesNonPositiveTotals() throws Exception {
        for (String amount : new String[]{"0", "-50"}) {
            var rows = new StringReader("total\n" + amount);
            assertEquals(amount, CsvValidateTaskHandler.validate(rows, "key", Map.of()).get("totalAmount").toString());
        }
    }

    @Test void rejectsInvalidData() {
        for (String csv : new String[]{"amount\ninvalid", "amount\n", "name\na"}) {
            assertThrows(IllegalArgumentException.class, () ->
                    CsvValidateTaskHandler.validate(new StringReader(csv), "key", Map.of()));
        }
    }

    @Test void comparesAtInclusiveThreshold() {
        var handler = new ConditionTaskHandler();
        for (int amount : new int[]{5000, 10000, 15000}) {
            assertEquals(amount >= 10000, handler.execute(Map.of("totalAmount", amount)).get("conditionResult"));
        }
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Map.of()));
    }

    @Test void propagatesMailFailure() {
        var sender = mock(JavaMailSender.class);
        doThrow(new IllegalStateException()).when(sender).send(any(SimpleMailMessage.class));
        assertThrows(IllegalStateException.class, () -> new SendEmailTaskHandler(sender).execute(Map.of()));
    }

    @Test void propagatesStorageFailures() throws Exception {
        var storage = mock(MinioClient.class);
        var failure = new IllegalStateException("offline");
        when(storage.putObject(any())).thenThrow(failure);
        when(storage.getObject(any())).thenThrow(failure);
        var report = new GenerateReportTaskHandler(storage, new ObjectMapper());
        var csv = new CsvValidateTaskHandler(storage);
        ReflectionTestUtils.setField(report, "bucket", "artifacts");
        ReflectionTestUtils.setField(csv, "bucket", "artifacts");
        String id = java.util.UUID.randomUUID().toString();
        assertSame(failure, assertThrows(IllegalStateException.class, () ->
                report.execute(Map.of("workspaceId", id, "executionId", id))).getCause());
        assertSame(failure, assertThrows(IllegalStateException.class, () ->
                csv.execute(Map.of("workspaceId", id, "artifactKey", "workspaces/" + id + "/uploads/test.csv"))));
        assertThrows(IllegalArgumentException.class, () ->
                csv.execute(Map.of("workspaceId", id, "artifactKey", "workspaces/other/uploads/test.csv")));
    }
}
