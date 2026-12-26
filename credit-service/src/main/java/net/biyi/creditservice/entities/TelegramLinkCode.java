
package net.biyi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "telegram_link_codes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLinkCode {

    @Id
    private String code;

    @Column(nullable = false)
    private String ownerSub;

    private String ownerName;

    @Column(nullable = false)
    private Instant expiresAt;
}
