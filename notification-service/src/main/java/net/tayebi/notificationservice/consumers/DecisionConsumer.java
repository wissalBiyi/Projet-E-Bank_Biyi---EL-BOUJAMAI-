package net.tayebi.notificationservice.consumers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.tayebi.notificationservice.entities.Notification;
import net.tayebi.notificationservice.events.CreditEvent;
import net.tayebi.notificationservice.repositories.NotificationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class DecisionConsumer {

    private final NotificationRepository repository;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${app.kafka.topic}")
    public void consume(String payload) {
        CreditEvent event = parse(payload);
        if (!"CREDIT_DECIDED".equals(event.eventType())) {
            return;
        }
        if (event.eventId() == null || event.customerId() == null || event.reference() == null
                || !("ACCEPTED".equals(event.status()) || "REJECTED".equals(event.status()))) {
            throw new IllegalArgumentException("Événement de décision incomplet : " + payload);
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Événement {} déjà traité", event.eventId());
            return;
        }

        String decision = "ACCEPTED".equals(event.status()) ? "acceptée" : "refusée";
        String message = "Votre demande de crédit " + event.reference() + " a été " + decision + "."
                + (event.reason() == null || event.reason().isBlank() ? "" : " Motif : " + event.reason());
        try {
            repository.saveAndFlush(Notification.builder()
                    .eventId(event.eventId())
                    .customerId(event.customerId())
                    .reference(event.reference())
                    .status(event.status())
                    .message(message)
                    .createdAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException e) {
            // La contrainte unique protège aussi contre un traitement concurrent
            if (!repository.existsByEventId(event.eventId())) {
                throw e;
            }
        }
    }

    private CreditEvent parse(String payload) {
        try {
            CreditEvent event = jsonMapper.readValue(payload, CreditEvent.class);
            if (event == null) {
                throw new IllegalArgumentException("Message vide");
            }
            return event;
        } catch (JacksonException e) {
            throw new IllegalArgumentException("JSON invalide : " + payload, e);
        }
    }
}
