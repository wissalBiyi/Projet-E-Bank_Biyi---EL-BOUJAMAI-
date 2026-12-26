package net.biyi.creditservice;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class CreditController {
    private final CreditService credits;
    private final TelegramLinkService links;

    public record NewRequest(BigDecimal amount, int durationMonths, String requestId) {}
    public record Decision(boolean accept, String reason) {}

    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void concurrentDecision() {}

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest submit(@RequestBody NewRequest body, @AuthenticationPrincipal Jwt jwt) {
        return credits.submit(jwt.getSubject(), jwt.getClaimAsString("preferred_username"),
                body.amount(), body.durationMonths(), "ANGULAR", body.requestId());
    }

    @GetMapping("/requests/mine")
    public List<CreditRequest> mine(@AuthenticationPrincipal Jwt jwt) {
        return credits.mine(jwt.getSubject());
    }

    @GetMapping("/requests/{reference}")
    public CreditRequest one(@PathVariable String reference, Authentication auth) {
        CreditRequest r = credits.find(reference);
        boolean advisor = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER"));
        if (!advisor && !r.getCustomerId().equals(auth.getName()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        return r;
    }

    @GetMapping("/advisor/requests")
    public List<CreditRequest> all(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return credits.search(from, to);
    }

    @GetMapping("/advisor/stats")
    public CreditService.Stats stats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return credits.stats(from, to);
    }

    @PostMapping("/advisor/requests/{reference}/decision")
    public CreditRequest decide(@PathVariable String reference, @RequestBody Decision body) {
        return credits.decide(reference, body.accept(), body.reason());
    }

    @PostMapping("/telegram/link-code")
    public Map<String, String> linkCode(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("code", links.createCode(jwt.getSubject(), jwt.getClaimAsString("preferred_username")));
    }
}
