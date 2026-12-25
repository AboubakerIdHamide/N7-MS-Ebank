package net.sdia.notificationservice.repositories;

import net.sdia.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
