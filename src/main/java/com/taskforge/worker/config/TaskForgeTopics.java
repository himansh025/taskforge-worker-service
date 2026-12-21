package com.taskforge.worker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration(proxyBeanMethods = false)
public class TaskForgeTopics {
    // Managed brokers may disable implicit creation by producers and consumers.
    @Bean
    KafkaAdmin.NewTopics workflowTopics() {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name("workflow.execution.requested.v1").partitions(1).build(),
                TopicBuilder.name("workflow.execution.updated.v1").partitions(1).build(),
                TopicBuilder.name("task.requested.v1").partitions(1).build(),
                TopicBuilder.name("task.completed.v1").partitions(1).build(),
                TopicBuilder.name("task.failed.v1").partitions(1).build());
    }
}
