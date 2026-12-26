
package net.biyi.creditservice.repositories;

import net.biyi.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface CreditRequestRepository
        extends JpaRepository<CreditRequest, String> {

    // Demandes d'un client, triées par date décroissante
    List<CreditRequest> findByOwnerSubOrderByCreatedAtDesc(String ownerSub);

    // Demandes créées pendant une période
    List<CreditRequest> findByCreatedAtBetween(Instant from, Instant to);
}
