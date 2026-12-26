
package net.biyi.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.*;
import net.biyi.creditservice.model.Channel;
import net.biyi.creditservice.model.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {

    @Id
    private String reference;

    private String ownerSub;

    private String ownerName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    private int durationMonths;

    @Enumerated(EnumType.STRING)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private Instant createdAt;

    private Instant decidedAt;

    private String decisionReason;

    private String decidedBy;
}
