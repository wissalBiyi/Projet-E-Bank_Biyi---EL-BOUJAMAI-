package net.biyi.creditservice;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Code à usage unique, valable 10 minutes, créé depuis une session Angular authentifiée. */
@Service @RequiredArgsConstructor
public class TelegramLinkService {
    private record Pending(String customerId, String customerName, Instant expiresAt) {}

    private final TelegramLinkRepository links;
    private final Map<String, Pending> codes = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String createCode(String customerId, String customerName) {
        codes.values().removeIf(p -> p.customerId().equals(customerId) || p.expiresAt().isBefore(Instant.now()));
        byte[] bytes = new byte[8];
        random.nextBytes(bytes);
        String code = HexFormat.of().formatHex(bytes);
        codes.put(code, new Pending(customerId, customerName, Instant.now().plusSeconds(600)));
        return code;
    }

    public void link(long chatId, String code) {
        Pending p = codes.remove(code);
        if (p == null || p.expiresAt().isBefore(Instant.now()))
            throw new IllegalArgumentException("Code invalide ou expiré");
        links.save(new TelegramLink(chatId, p.customerId(), p.customerName()));
    }

    public TelegramLink require(long chatId) {
        return links.findById(chatId).orElseThrow(() ->
                new IllegalArgumentException("Compte non associé. Générez un code dans Angular puis /link CODE"));
    }
}
