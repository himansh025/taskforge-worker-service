package com.taskforge.worker.handler;

import com.taskforge.common.model.TaskType;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class SendEmailTaskHandler implements TaskHandler {
    private final JavaMailSender sender;

    @Override
    public TaskType getSupportedType() {
        return TaskType.SEND_EMAIL;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        String recipient = input.getOrDefault("recipient", "ops@taskforge.local").toString();
        String subject = input.getOrDefault("subject", "TaskForge Workflow Notification").toString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("system@taskforge.local");
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText("TaskForge execution " + input.get("executionId") + "\nBranch: "
                + input.getOrDefault("branch", "unspecified") + "\nAmount: " + input.get("totalAmount"));
        sender.send(message);
        return Map.of("deliveryStatus", "ACCEPTED", "recipient", recipient, "subject", subject);
    }
}
