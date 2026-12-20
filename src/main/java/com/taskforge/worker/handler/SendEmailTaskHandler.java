package com.taskforge.worker.handler;

import com.taskforge.common.model.TaskType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SendEmailTaskHandler implements TaskHandler {
    private final JavaMailSender sender;
    private final String from;

    public SendEmailTaskHandler(JavaMailSender sender,
            @Value("${BREVO_SENDER_EMAIL:system@taskforge.local}") String from) {
        this.sender = sender;
        this.from = from;
    }

    @Override
    public TaskType getSupportedType() {
        return TaskType.SEND_EMAIL;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        String recipient = input.getOrDefault("recipient", "ops@taskforge.local").toString();
        String subject = input.getOrDefault("subject", "TaskForge Workflow Notification").toString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText("TaskForge execution " + input.get("executionId") + "\nBranch: "
                + input.getOrDefault("branch", "unspecified") + "\nAmount: " + input.get("totalAmount"));
        sender.send(message);
        return Map.of("deliveryStatus", "ACCEPTED", "recipient", recipient, "subject", subject);
    }
}
