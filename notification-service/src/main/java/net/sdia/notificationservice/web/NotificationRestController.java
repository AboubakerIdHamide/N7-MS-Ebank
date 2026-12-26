package net.sdia.notificationservice.web;

import net.sdia.notificationservice.entities.Notification;
import net.sdia.notificationservice.services.NotificationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
        return service.getForCustomer(customerId(jwt));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAuthority('CLIENT')")
    public long getUnreadCount(@AuthenticationPrincipal Jwt jwt) {
        return service.getUnreadCount(customerId(jwt));
    }

    @PostMapping("/mark-seen")
    @PreAuthorize("hasAuthority('CLIENT')")
    public ResponseEntity<Void> markAllSeen(@AuthenticationPrincipal Jwt jwt) {
        service.markAllSeen(customerId(jwt));
        return ResponseEntity.noContent().build();
    }

    private static Long customerId(Jwt jwt) {
        String customerId = jwt.getClaimAsString("customer_id");
        if (customerId == null || !customerId.matches("[0-9]+")) {
            throw new AccessDeniedException("Customer identity is missing");
        }
        return Long.valueOf(customerId);
    }
}
