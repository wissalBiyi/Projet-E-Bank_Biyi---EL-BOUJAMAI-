
package net.biyi.creditservice.repositories;

import net.biyi.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface TelegramLinkCodeRepository
        extends JpaRepository<TelegramLinkCode, String> {

    Optional<TelegramLinkCode> findByCodeAndExpiresAtAfter(
            String code, Instant now
    );
}
