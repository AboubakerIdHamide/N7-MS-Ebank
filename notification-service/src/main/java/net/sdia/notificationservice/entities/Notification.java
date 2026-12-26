package net.sdia.notificationservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "client_notifications")
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String eventId;
    private String reference;
    private Long customerId;
    private String status;
    private String decisionReason;
    private Instant createdAt;
    @Column(nullable = false)
    private boolean seen;

    protected Notification() {}

    public Notification(String eventId, String reference, Long customerId, String status,
                        String decisionReason, Instant createdAt) {
        this.eventId = eventId;
        this.reference = reference;
        this.customerId = customerId;
        this.status = status;
        this.decisionReason = decisionReason;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getReference() { return reference; }
    public Long getCustomerId() { return customerId; }
    public String getStatus() { return status; }
    public String getDecisionReason() { return decisionReason; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isSeen() { return seen; }
}
