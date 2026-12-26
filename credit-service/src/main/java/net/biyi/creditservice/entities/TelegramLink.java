
package net.biyi.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "telegram_links")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLink {

    @Id
    private Long chatId;

    @Column(nullable = false, unique = true)
    private String ownerSub;

    private String ownerName;
}
