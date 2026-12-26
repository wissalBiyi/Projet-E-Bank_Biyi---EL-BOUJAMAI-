
package net.biyi.creditservice.config;

import org.apache.kafka.clients.admin.NewTopic;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    public NewTopic createdTopic() {
        return TopicBuilder
                .name("credit.request.created")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic decidedTopic() {
        return TopicBuilder
                .name("credit.request.decided")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
