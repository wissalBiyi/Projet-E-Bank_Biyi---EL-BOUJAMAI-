package net.biyi.creditservice;

import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TelegramLink {
    @Id private Long chatId;
    private String customerId;
    private String customerName;
}
