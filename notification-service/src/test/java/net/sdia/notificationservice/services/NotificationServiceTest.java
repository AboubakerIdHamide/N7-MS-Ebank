package net.sdia.notificationservice.services;

import net.sdia.notificationservice.entities.Notification;
import net.sdia.notificationservice.events.CreditEvent;
import net.sdia.notificationservice.repositories.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationRepository repository;
    @InjectMocks NotificationService service;

    @Test
    void storesOneNotificationForCreditDecision() {
        CreditEvent event = new CreditEvent("event-1", "REQUEST_DECIDED", "CR-abc", 1L,
                new BigDecimal("50000"), 24, "TELEGRAM", "ACCEPTED", "Eligible", Instant.parse("2026-12-25T08:00:00Z"));
        when(repository.existsByEventId("event-1")).thenReturn(false);

        service.consume(event);

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(saved.capture());
        assertEquals("event-1", saved.getValue().getEventId());
        assertEquals("CR-abc", saved.getValue().getReference());
        assertEquals("ACCEPTED", saved.getValue().getStatus());
        assertEquals(1L, saved.getValue().getCustomerId());
    }

    @Test
    void ignoresSubmissionEventsAndReplayedDecisionEvents() {
        CreditEvent submitted = new CreditEvent("event-2", "REQUEST_SUBMITTED", "CR-def", 1L,
                BigDecimal.TEN, 12, "ANGULAR", "PENDING", null, Instant.now());
        CreditEvent replayed = new CreditEvent("event-1", "REQUEST_DECIDED", "CR-abc", 1L,
                BigDecimal.TEN, 12, "ANGULAR", "REJECTED", "Incomplete", Instant.now());
        when(repository.existsByEventId("event-1")).thenReturn(true);

        service.consume(submitted);
        service.consume(replayed);

        verify(repository, never()).save(any());
    }
}
