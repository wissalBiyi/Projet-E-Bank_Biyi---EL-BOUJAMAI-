package net.biyi.creditservice;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service @Transactional @RequiredArgsConstructor
public class CreditService {
    private final CreditRequestRepository requests;
    private final OutboxRepository outbox;
    private final JsonMapper json;

    public record Stats(long pending, long accepted, long rejected, double averageDecisionMinutes) {}

    /** Validation unique pour les deux canaux. customerId vient toujours d'une identité vérifiée. */
    public CreditRequest submit(String customerId, String customerName, BigDecimal amount,
                                int durationMonths, String channel, String requestId) {
        if (amount == null || amount.compareTo(BigDecimal.valueOf(1000)) < 0
                || amount.compareTo(BigDecimal.valueOf(1_000_000)) > 0)
            throw bad("Le montant doit être entre 1 000 et 1 000 000");
        if (durationMonths < 6 || durationMonths > 360)
            throw bad("La durée doit être entre 6 et 360 mois");
        if (requestId == null || requestId.isBlank()) throw bad("Identifiant de confirmation manquant");

        Optional<CreditRequest> existing = requests.findByRequestId(requestId);
        if (existing.isPresent()) {
            if (!existing.get().getCustomerId().equals(customerId)) throw bad("Identifiant déjà utilisé");
            return existing.get();
        }
        CreditRequest r = new CreditRequest();
        r.setReference("CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setRequestId(requestId);
        r.setCustomerId(customerId);
        r.setCustomerName(customerName);
        r.setAmount(amount);
        r.setDurationMonths(durationMonths);
        r.setChannel(channel);
        r.setStatus("PENDING");
        r.setCreatedAt(Instant.now());
        r = requests.save(r);
        record(r, "CREDIT_CREATED");
        return r;
    }

    public CreditRequest decide(String reference, boolean accept, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500)
            throw bad("Un motif (500 caractères maximum) est obligatoire");
        CreditRequest r = find(reference);
        if (!"PENDING".equals(r.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Demande déjà traitée");
        r.setStatus(accept ? "ACCEPTED" : "REJECTED");
        r.setReason(reason.trim());
        r.setDecidedAt(Instant.now());
        record(r, "CREDIT_DECIDED");
        return r;
    }

    public CreditRequest find(String reference) {
        return requests.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    public List<CreditRequest> mine(String customerId) {
        return requests.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /** Filtre sur la date de dépôt, bornes incluses. */
    public List<CreditRequest> search(LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        return requests.findAll().stream()
                .filter(r -> from == null || !r.getCreatedAt().atZone(zone).toLocalDate().isBefore(from))
                .filter(r -> to == null || !r.getCreatedAt().atZone(zone).toLocalDate().isAfter(to))
                .sorted(Comparator.comparing(CreditRequest::getCreatedAt).reversed())
                .toList();
    }

    public Stats stats(LocalDate from, LocalDate to) {
        List<CreditRequest> list = search(from, to);
        double average = list.stream().filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).toSeconds())
                .average().orElse(0) / 60.0;
        return new Stats(count(list, "PENDING"), count(list, "ACCEPTED"), count(list, "REJECTED"), average);
    }

    private long count(List<CreditRequest> list, String status) {
        return list.stream().filter(r -> status.equals(r.getStatus())).count();
    }

    private void record(CreditRequest r, String type) {
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventId", eventId);
        event.put("eventType", type);
        event.put("reference", r.getReference());
        event.put("customerId", r.getCustomerId());
        event.put("status", r.getStatus());
        event.put("reason", r.getReason());
        event.put("occurredAt", Instant.now().toString());
        outbox.save(new OutboxEvent(eventId, r.getReference(), json.writeValueAsString(event), Instant.now(), false));
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
