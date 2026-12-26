
package net.biyi.auditservice.consumers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.biyi.auditservice.entities.AuditEntry;
import net.biyi.auditservice.events.CreditEvent;
import net.biyi.auditservice.repositories.AuditRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuditConsumer {

    private final AuditRepository repository;
    private final ObjectMapper mapper;

    @KafkaListener(
            topics = {
                    "credit.request.created",
                    "credit.request.decided"
            },
            groupId = "audit-service-group"
    )
    public void on(String payload) {

        try {
            CreditEvent event = mapper.readValue(payload, CreditEvent.class);

            if (repository.existsByEventId(event.eventId())) {
                log.info("Événement {} déjà audité, ignoré", event.eventId());
                return;
            }

            AuditEntry entry = AuditEntry.builder()
                    .eventId(event.eventId())
                    .reference(event.reference())
                    .type(event.type())
                    .status(event.status())
                    .channel(event.channel())
                    .amount(event.amount())
                    .durationMonths(event.durationMonths())
                    .decisionReason(event.decisionReason())
                    .occurredAt(event.occurredAt())
                    .build();

            repository.save(entry);

            log.info("Événement {} enregistré dans l'audit", event.eventId());

        } catch (DataIntegrityViolationException exception) {
            log.info("Événement déjà enregistré, doublon ignoré");

        } catch (Exception exception) {
            log.error("Erreur lors du traitement de l'événement Kafka", exception);
            throw new RuntimeException("Échec du traitement de l'événement d'audit", exception);
        }
    }
}
