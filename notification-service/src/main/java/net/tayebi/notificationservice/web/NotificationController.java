package net.tayebi.notificationservice.web;

import lombok.RequiredArgsConstructor;
import net.tayebi.notificationservice.entities.Notification;
import net.tayebi.notificationservice.repositories.NotificationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository repository;

    // L'identité vient du jeton, jamais d'un paramètre envoyé par le client
    @GetMapping("/notifications")
    public List<Notification> myNotifications(Authentication authentication) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(authentication.getName());
    }
}
