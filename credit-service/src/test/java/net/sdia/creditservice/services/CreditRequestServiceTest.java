package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.repositories.CreditRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditRequestServiceTest {
    @Mock CreditRequestRepository repository;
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
        assertThrows(IllegalArgumentException.class, () -> service.decide(4L, CreditRequestStatus.ACCEPTED, " "));
    }
}
