package net.sdia.notificationservice.events;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditEvent(String eventId, String type, String reference, Long customerId,
                          BigDecimal amount, Integer durationMonths, String channel,
                          String status, String decisionReason, Instant occurredAt) {}
