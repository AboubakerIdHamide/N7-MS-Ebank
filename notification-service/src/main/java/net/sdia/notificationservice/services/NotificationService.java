package net.sdia.notificationservice.services;

import net.sdia.notificationservice.entities.Notification;
import net.sdia.notificationservice.events.CreditEvent;
import net.sdia.notificationservice.repositories.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void consume(CreditEvent event) {
        if (!"REQUEST_DECIDED".equals(event.type()) || repository.existsByEventId(event.eventId())) return;
        repository.save(new Notification(event.eventId(), event.reference(), event.customerId(), event.status(),
                event.decisionReason(), event.occurredAt() == null ? Instant.now() : event.occurredAt()));
    }

    public List<Notification> getForCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public long getUnreadCount(Long customerId) {
        return repository.countByCustomerIdAndSeenFalse(customerId);
    }

    @Transactional
    public void markAllSeen(Long customerId) {
        repository.markAllSeenByCustomerId(customerId);
    }
}
