package net.biyi.creditservice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Slf4j @Component @RequiredArgsConstructor
public class OutboxPublisher {
    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    @Value("${app.kafka.topic}") private String topic;

    @Scheduled(fixedDelay = 2000)
    public void publish() {
        for (OutboxEvent e : outbox.findTop50BySentFalseOrderByCreatedAt()) {
            try {
                kafka.send(topic, e.getReference(), e.getPayload()).get(10, TimeUnit.SECONDS);
                e.setSent(true);
                outbox.save(e);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                log.warn("Kafka indisponible, nouvel essai plus tard : {}", ex.getMessage());
                return; // on conserve l'ordre
            }
        }
    }
}
