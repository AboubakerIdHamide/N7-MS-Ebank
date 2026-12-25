package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.repositories.CreditRequestRepository;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CreditRequestService {
    private final CreditRequestRepository repository;

    public CreditRequestService(CreditRequestRepository repository) {
        this.repository = repository;
    }

    public CreditRequest createRequest(Long customerId, BigDecimal amount, Integer durationMonths) {
        if (customerId == null || customerId <= 0) throw new IllegalArgumentException("Invalid customer identity");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero");
        if (durationMonths == null || durationMonths <= 0) throw new IllegalArgumentException("Duration must be greater than zero");
        CreditRequest request = new CreditRequest();
        request.setReference("CR-" + UUID.randomUUID());
        request.setCustomerId(customerId);
        request.setAmount(amount);
        request.setDurationMonths(durationMonths);
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSubmittedAt(Instant.now());
        return repository.save(request);
    }

    public List<CreditRequest> getRequestsForCustomer(Long customerId) {
        return repository.findByCustomerIdOrderBySubmittedAtDesc(customerId);
    }

    public List<CreditRequest> getAllRequests() {
        return repository.findAllByOrderBySubmittedAtDesc();
    }

    public CreditRequest decide(Long id, CreditRequestStatus status, String reason) {
        if (status != CreditRequestStatus.ACCEPTED && status != CreditRequestStatus.REJECTED) {
            throw new IllegalArgumentException("Decision must be ACCEPTED or REJECTED");
        }
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Decision reason is required");
        CreditRequest request = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Credit request not found"));
        if (request.getStatus() != CreditRequestStatus.PENDING) {
            throw new IllegalStateException("Credit request has already been decided");
        }
        request.setStatus(status);
        request.setDecisionReason(reason.trim());
        request.setDecidedAt(Instant.now());
        return repository.save(request);
    }
}
