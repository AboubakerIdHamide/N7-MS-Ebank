package net.sdia.creditservice.events;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestChannel;
import net.sdia.creditservice.entities.CreditRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditEvent(
        String eventId,
        Type type,
        String reference,
        Long customerId,
        BigDecimal amount,
        Integer durationMonths,
        CreditRequestChannel channel,
        CreditRequestStatus status,
        String decisionReason,
        Instant occurredAt) {

    public enum Type { REQUEST_SUBMITTED, REQUEST_DECIDED }

    public static CreditEvent from(CreditRequest request, Type type) {
        return new CreditEvent(UUID.randomUUID().toString(), type, request.getReference(), request.getCustomerId(),
                request.getAmount(), request.getDurationMonths(), request.getChannel(), request.getStatus(),
                request.getDecisionReason(), Instant.now());
    }
}
