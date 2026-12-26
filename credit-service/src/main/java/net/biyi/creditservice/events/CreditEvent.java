
package net.biyi.creditservice.events;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditEvent(
        String eventId,
        String type,
        String reference,
        String ownerSub,
        BigDecimal amount,
        int durationMonths,
        String status,
        String decisionReason,
        String channel,
        Instant occurredAt
) {}
