package net.tayebi.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String status;

    @Column(length = 1000)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;
}
