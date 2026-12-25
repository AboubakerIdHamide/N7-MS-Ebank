package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.events.CreditEvent;
import net.sdia.creditservice.events.CreditRequestEventPublisher;
import net.sdia.creditservice.repositories.CreditRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditRequestServiceTest {
    @Mock CreditRequestRepository repository;
    @Mock CreditRequestEventPublisher eventPublisher;
    @InjectMocks CreditRequestService service;

    @Test
    void createsPendingRequestWithReferenceAndCustomer() {
        when(repository.save(any(CreditRequest.class))).thenAnswer(call -> call.getArgument(0));

        CreditRequest request = service.createRequest(1L, new BigDecimal("120000"), 48);

        assertTrue(request.getReference().startsWith("CR-"));
        assertEquals(1L, request.getCustomerId());
        assertEquals(new BigDecimal("120000"), request.getAmount());
        assertEquals(48, request.getDurationMonths());
        assertEquals(CreditRequestStatus.PENDING, request.getStatus());
        assertNotNull(request.getSubmittedAt());
        verify(eventPublisher).publish(request, CreditEvent.Type.REQUEST_SUBMITTED);
    }

    @Test
    void refusesInvalidAmountOrDuration() {
        assertThrows(IllegalArgumentException.class, () -> service.createRequest(1L, BigDecimal.ZERO, 12));
        assertThrows(IllegalArgumentException.class, () -> service.createRequest(1L, BigDecimal.TEN, 0));
    }

    @Test
    void recordsAdviserDecisionAndRequiresReason() {
        CreditRequest request = new CreditRequest();
        request.setId(4L);
        request.setStatus(CreditRequestStatus.PENDING);
        when(repository.findById(4L)).thenReturn(Optional.of(request));
        when(repository.save(request)).thenReturn(request);

        CreditRequest decided = service.decide(4L, CreditRequestStatus.REJECTED, "Insufficient income");

        assertEquals(CreditRequestStatus.REJECTED, decided.getStatus());
        assertEquals("Insufficient income", decided.getDecisionReason());
        assertNotNull(decided.getDecidedAt());
        verify(eventPublisher).publish(decided, CreditEvent.Type.REQUEST_DECIDED);
        assertThrows(IllegalArgumentException.class, () -> service.decide(4L, CreditRequestStatus.ACCEPTED, " "));
    }

    @Test
    void dashboardCountsRequestsAndAveragesOnlyCompletedDecisionTime() {
        CreditRequest accepted = request(CreditRequestStatus.ACCEPTED,
                "2026-05-10T10:00:00Z", "2026-05-10T12:00:00Z");
        CreditRequest rejected = request(CreditRequestStatus.REJECTED,
                "2026-05-11T10:00:00Z", "2026-05-11T14:00:00Z");
        CreditRequest pending = request(CreditRequestStatus.PENDING, "2026-05-12T10:00:00Z", null);
        when(repository.findAllByOrderBySubmittedAtDesc()).thenReturn(List.of(accepted, rejected, pending));

        var dashboard = service.dashboard(LocalDate.parse("2026-05-10"), LocalDate.parse("2026-05-11"));

        assertEquals(1, dashboard.accepted());
        assertEquals(1, dashboard.rejected());
        assertEquals(0, dashboard.pending());
        assertEquals(3.0, dashboard.averageDecisionHours());
    }

    private CreditRequest request(CreditRequestStatus status, String submittedAt, String decidedAt) {
        CreditRequest request = new CreditRequest();
        request.setStatus(status);
        request.setSubmittedAt(Instant.parse(submittedAt));
        request.setDecidedAt(decidedAt == null ? null : Instant.parse(decidedAt));
        return request;
    }
}
