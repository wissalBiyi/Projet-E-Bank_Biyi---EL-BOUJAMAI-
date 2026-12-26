
package net.biyi.creditservice.services;

import lombok.RequiredArgsConstructor;
import net.biyi.creditservice.entities.CreditRequest;
import net.biyi.creditservice.entities.TelegramLink;
import net.biyi.creditservice.events.CreditEventPublisher;
import net.biyi.creditservice.model.Channel;
import net.biyi.creditservice.model.CreditStatus;
import net.biyi.creditservice.repositories.CreditRequestRepository;
import net.biyi.creditservice.repositories.TelegramLinkRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CreditService {

    private final CreditRequestRepository repository;
    private final TelegramLinkRepository telegramLinkRepository;
    private final CreditEventPublisher publisher;

    // Statistiques du dashboard conseiller
    public record Stats(
            long pending,
            long accepted,
            long refused,
            double avgDecisionSeconds
    ) {}

    // 1. Déposer une demande depuis Angular
    public CreditRequest submitFromAngular(
            String ownerSub,
            String ownerName,
            BigDecimal amount,
            int durationMonths
    ) {
        return createRequest(
                ownerSub,
                ownerName,
                amount,
                durationMonths,
                Channel.ANGULAR
        );
    }

    // 2. Déposer une demande depuis Telegram
    public CreditRequest submitFromTelegram(
            Long chatId,
            BigDecimal amount,
            int durationMonths
    ) {
        TelegramLink link = telegramLinkRepository.findById(chatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Compte Telegram non associé à un compte E-Bank"
                ));

        return createRequest(
                link.getOwnerSub(),
                link.getOwnerName(),
                amount,
                durationMonths,
                Channel.TELEGRAM
        );
    }

    // Méthode commune aux deux canaux
    private CreditRequest createRequest(
            String ownerSub,
            String ownerName,
            BigDecimal amount,
            int durationMonths,
            Channel channel
    ) {
        if (ownerSub == null || ownerSub.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identité du client invalide"
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Montant invalide"
            );
        }

        if (durationMonths <= 0 || durationMonths > 360) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Durée invalide (1 à 360 mois)"
            );
        }

        CreditRequest request = CreditRequest.builder()
                .reference("CR-" + UUID.randomUUID()
                        .toString().toUpperCase())
                .ownerSub(ownerSub)
                .ownerName(ownerName)
                .amount(amount)
                .durationMonths(durationMonths)
                .status(CreditStatus.PENDING)
                .channel(channel)
                .createdAt(Instant.now())
                .build();

        request = repository.save(request);

        publisher.publishCreated(request);

        return request;
    }

    // 3. Accepter ou refuser une demande
    public CreditRequest decide(
            String reference,
            boolean accept,
            String reason,
            String advisorSub
    ) {
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le motif de décision est obligatoire"
            );
        }

        CreditRequest request = repository.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable"
                ));

        if (request.getStatus() != CreditStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette demande a déjà été traitée"
            );
        }

        request.setStatus(
                accept ? CreditStatus.ACCEPTED : CreditStatus.REFUSED
        );

        request.setDecisionReason(reason);
        request.setDecidedBy(advisorSub);
        request.setDecidedAt(Instant.now());

        request = repository.save(request);

        publisher.publishDecided(request);

        return request;
    }

    // 4. Consulter une demande appartenant à un client
    @Transactional(readOnly = true)
    public CreditRequest getFor(
            String reference,
            String ownerSub
    ) {
        CreditRequest request = repository.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable"
                ));

        if (!request.getOwnerSub().equals(ownerSub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette demande ne vous appartient pas"
            );
        }

        return request;
    }
    // Consulter une demande depuis l'espace conseiller
    @Transactional(readOnly = true)
    public CreditRequest getForAdvisor(String reference) {
        return repository.findById(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable"
                ));
    }
    // 5. Consulter ses propres demandes depuis Angular
    @Transactional(readOnly = true)
    public List<CreditRequest> mine(String ownerSub) {
        return repository.findByOwnerSubOrderByCreatedAtDesc(ownerSub);
    }

    // 6. Consulter ses propres demandes depuis Telegram
    @Transactional(readOnly = true)
    public List<CreditRequest> mineFromTelegram(Long chatId) {
        TelegramLink link = telegramLinkRepository.findById(chatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Compte Telegram non associé"
                ));

        return mine(link.getOwnerSub());
    }

    // 7. Consulter toutes les demandes (conseiller)
    @Transactional(readOnly = true)
    public List<CreditRequest> all() {
        return repository.findAll();
    }

    // 8. Statistiques du dashboard conseiller
    @Transactional(readOnly = true)
    public Stats stats(Instant from, Instant to) {

        if (from == null || to == null || from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Période invalide"
            );
        }

        List<CreditRequest> requests =
                repository.findByCreatedAtBetween(from, to);

        long pending = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.PENDING)
                .count();

        long accepted = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.ACCEPTED)
                .count();

        long refused = requests.stream()
                .filter(r -> r.getStatus() == CreditStatus.REFUSED)
                .count();

        double average = requests.stream()
                .filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(
                        r.getCreatedAt(),
                        r.getDecidedAt()
                ).toSeconds())
                .average()
                .orElse(0);

        return new Stats(
                pending,
                accepted,
                refused,
                average
        );
    }
}
