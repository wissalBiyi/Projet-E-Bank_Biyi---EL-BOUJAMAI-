package net.biyi.creditservice;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity @Getter @Setter @NoArgsConstructor
public class CreditRequest {
    @Id private String reference;
    @Column(nullable = false, unique = true) private String requestId; // anti double dépôt
    @Column(nullable = false) private String customerId;
    private String customerName;
    private BigDecimal amount;
    private int durationMonths;
    private String channel;          // ANGULAR ou TELEGRAM
    private String status;           // PENDING, ACCEPTED, REJECTED
    @Column(length = 500) private String reason;
    private Instant createdAt;
    private Instant decidedAt;
    @Version private Long version;   // deux décisions simultanées : une seule passe
}
