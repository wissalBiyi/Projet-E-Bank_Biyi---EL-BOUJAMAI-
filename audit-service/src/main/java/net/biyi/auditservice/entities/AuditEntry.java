
package net.biyi.auditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "audit_entries",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "eventId")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    private String reference;

    private String type;

    private String status;

    private String channel;

    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    private Integer durationMonths;

    private String decisionReason;

    private Instant occurredAt;
}
