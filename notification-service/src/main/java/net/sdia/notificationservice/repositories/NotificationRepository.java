package net.sdia.notificationservice.repositories;

import net.sdia.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    long countByCustomerIdAndSeenFalse(Long customerId);

    @Modifying
    @Query("update Notification n set n.seen = true where n.customerId = :customerId and n.seen = false")
    int markAllSeenByCustomerId(@Param("customerId") Long customerId);
}
