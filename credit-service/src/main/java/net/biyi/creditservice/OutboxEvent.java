package net.biyi.creditservice;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

/** Événement écrit dans la même transaction que la demande, publié ensuite vers Kafka. */
@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class OutboxEvent {
    @Id private String eventId;
    private String reference;
    @Column(length = 4000) private String payload;
    private Instant createdAt;
    private boolean sent;
}
