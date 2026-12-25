package net.sdia.notificationservice.web;

import net.sdia.notificationservice.entities.Notification;
import net.sdia.notificationservice.services.NotificationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationRestController {
    private final NotificationService service;

    public NotificationRestController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLIENT')")
    public List<Notification> getNotifications(@AuthenticationPrincipal Jwt jwt) {
        String customerId = jwt.getClaimAsString("customer_id");
        if (customerId == null || !customerId.matches("[0-9]+")) {
            throw new AccessDeniedException("Customer identity is missing");
        }
        return service.getForCustomer(Long.valueOf(customerId));
    }
}
