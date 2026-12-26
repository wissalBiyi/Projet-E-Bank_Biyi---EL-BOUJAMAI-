
package net.biyi.creditservice.repositories;

import net.biyi.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository
        extends JpaRepository<TelegramLink, Long> {

    Optional<TelegramLink> findByOwnerSub(String ownerSub);
}

