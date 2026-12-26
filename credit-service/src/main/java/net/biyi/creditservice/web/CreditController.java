
package net.biyi.creditservice.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

import net.biyi.creditservice.entities.CreditRequest;
import net.biyi.creditservice.services.CreditService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
@RequiredArgsConstructor
public class CreditController {

    private final CreditService service;

    public record CreateCreditDTO(
            @NotNull
            @DecimalMin(value = "0.0", inclusive = false)
            BigDecimal amount,

            @Min(1)
            @Max(360)
            int durationMonths
    ) {}

    public record DecisionDTO(
            boolean accepted,

            @NotBlank
            String reason
    ) {}

    // 1. Créer une demande depuis Angular
    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest create(
            @Valid @RequestBody CreateCreditDTO dto,
            JwtAuthenticationToken auth
    ) {
        String ownerSub = auth.getToken().getSubject();

        String ownerName = auth.getToken()
                .getClaimAsString("preferred_username");

        return service.submitFromAngular(
                ownerSub,
                ownerName,
                dto.amount(),
                dto.durationMonths()
        );
    }

    // 2. Consulter ses propres demandes
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> mine(JwtAuthenticationToken auth) {

        return service.mine(
                auth.getToken().getSubject()
        );
    }

    // 3. Consulter une demande
    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public CreditRequest one(
            @PathVariable String reference,
            JwtAuthenticationToken auth
    ) {
        boolean isAdvisor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADVISOR"));

        if (isAdvisor) {
            return service.getForAdvisor(reference);
        }

        return service.getFor(
                reference,
                auth.getToken().getSubject()
        );
    }

    // 4. Consulter toutes les demandes (conseiller)
    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequest> all() {
        return service.all();
    }

    // 5. Accepter ou refuser une demande
    @PutMapping("/{reference}/decision")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditRequest decide(
            @PathVariable String reference,
            @Valid @RequestBody DecisionDTO dto,
            JwtAuthenticationToken auth
    ) {
        String advisorSub = auth.getToken().getSubject();

        return service.decide(
                reference,
                dto.accepted(),
                dto.reason(),
                advisorSub
        );
    }

    // 6. Statistiques du dashboard conseiller
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditService.Stats stats(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {
        Instant start = from != null ? from : Instant.EPOCH;
        Instant end = to != null
                ? to
                : Instant.now().plus(1, ChronoUnit.DAYS);

        return service.stats(start, end);
    }
}
