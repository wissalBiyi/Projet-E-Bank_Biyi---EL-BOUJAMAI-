
package net.biyi.creditservice.events;

import lombok.RequiredArgsConstructor;
import net.biyi.creditservice.entities.CreditRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreditEventPublisher {

    public static final String TOPIC_CREATED = "credit.request.created";
    public static final String TOPIC_DECIDED = "credit.request.decided";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper mapper;

    public void publishCreated(CreditRequest request) {
        send(TOPIC_CREATED, "CREDIT_REQUEST_CREATED", request);
    }

    public void publishDecided(CreditRequest request) {
        send(TOPIC_DECIDED, "CREDIT_REQUEST_DECIDED", request);
    }

    private void send(String topic, String type, CreditRequest request) {

        CreditEvent event = new CreditEvent(
                UUID.randomUUID().toString(),
                type,
                request.getReference(),
                request.getOwnerSub(),
                request.getAmount(),
                request.getDurationMonths(),
                request.getStatus().name(),
                request.getDecisionReason(),
                request.getChannel().name(),
                Instant.now()
        );

        try {
            String message = mapper.writeValueAsString(event);

            // La référence de la demande est la clé Kafka.
            kafkaTemplate.send(topic, request.getReference(), message);

        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "Erreur lors de la sérialisation de l'événement Kafka", e
            );
        }
    }
}
