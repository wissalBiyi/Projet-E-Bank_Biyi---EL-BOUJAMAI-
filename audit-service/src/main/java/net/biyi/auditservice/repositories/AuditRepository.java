
package net.biyi.auditservice.repositories;

import net.biyi.auditservice.entities.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditRepository extends JpaRepository<AuditEntry, Long> {

    // Vérifier si un événement a déjà été enregistré
    boolean existsByEventId(String eventId);

    // Récupérer l'historique d'un crédit
    List<AuditEntry> findByReferenceOrderByOccurredAtAsc(String reference);
}
