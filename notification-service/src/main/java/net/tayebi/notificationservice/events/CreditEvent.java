package net.tayebi.notificationservice.events;

import java.time.Instant;

/** Contrat JSON partagé avec le microservice de crédit (clé Kafka = reference). */
public record CreditEvent(
        String eventId,     // UUID unique, sert à éviter les doublons
        String eventType,   // CREDIT_CREATED ou CREDIT_DECIDED
        String reference,   // référence de la demande
        String customerId,  // "sub" Keycloak du client
        String status,      // PENDING, ACCEPTED ou REJECTED
        String reason,      // motif de la décision
        Instant occurredAt) {
}
