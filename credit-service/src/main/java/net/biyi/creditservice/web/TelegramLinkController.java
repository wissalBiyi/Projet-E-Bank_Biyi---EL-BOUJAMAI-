
package net.biyi.creditservice.web;

import lombok.RequiredArgsConstructor;
import net.biyi.creditservice.entities.TelegramLink;
import net.biyi.creditservice.entities.TelegramLinkCode;
import net.biyi.creditservice.repositories.TelegramLinkCodeRepository;
import net.biyi.creditservice.repositories.TelegramLinkRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/telegram")
@RequiredArgsConstructor
public class TelegramLinkController {

    private final TelegramLinkCodeRepository codes;
    private final TelegramLinkRepository links;

    private final SecureRandom random = new SecureRandom();

    public record LinkDTO(String code, Long chatId) {}

    // Génération d'un code par un client connecté sur Angular
    @PostMapping("/link-code")
    @PreAuthorize("hasAuthority('CLIENT')")
    public Map<String, Object> createCode(JwtAuthenticationToken auth) {

        String code = String.format("%06d", random.nextInt(1_000_000));

        String ownerSub = auth.getToken().getSubject();
        String ownerName = auth.getToken().getClaimAsString("preferred_username");

        TelegramLinkCode linkCode = new TelegramLinkCode(
                code,
                ownerSub,
                ownerName,
                Instant.now().plusSeconds(600)
        );

        codes.save(linkCode);

        return Map.of(
                "code", code,
                "expiresInSeconds", 600
        );
    }

    // Association du compte Telegram par le bot
    @PostMapping("/link")
    @PreAuthorize("hasAuthority('BOT')")
    public Map<String, String> link(@RequestBody LinkDTO dto) {

        TelegramLinkCode code = codes.findById(dto.code())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Code invalide"
                ));

        if (code.getExpiresAt().isBefore(Instant.now())) {
            codes.delete(code);

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Code expiré"
            );
        }

        TelegramLink telegramLink = new TelegramLink(
                dto.chatId(),
                code.getOwnerSub(),
                code.getOwnerName()
        );

        links.save(telegramLink);

        codes.delete(code);

        return Map.of("ownerName", code.getOwnerName());
    }

    // Récupération de l'identité associée à un chat Telegram
    @GetMapping("/links/{chatId}")
    @PreAuthorize("hasAuthority('BOT')")
    public TelegramLink find(@PathVariable Long chatId) {

        return links.findById(chatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Compte Telegram non lié"
                ));
    }
}
