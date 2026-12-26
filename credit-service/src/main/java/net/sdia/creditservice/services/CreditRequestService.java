package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.entities.CreditRequestChannel;
import net.sdia.creditservice.events.CreditEvent;
import net.sdia.creditservice.events.CreditRequestEventPublisher;
import net.sdia.creditservice.repositories.CreditRequestRepository;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class CreditRequestService {
    private final CreditRequestRepository repository;
    private final CreditRequestEventPublisher eventPublisher;

    public CreditRequestService(CreditRequestRepository repository, CreditRequestEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public CreditRequest createRequest(Long customerId, BigDecimal amount, Integer durationMonths) {
        return createRequest(customerId, amount, durationMonths, CreditRequestChannel.ANGULAR);
    }

    public CreditRequest createRequest(Long customerId, BigDecimal amount, Integer durationMonths, CreditRequestChannel channel) {
        if (customerId == null || customerId <= 0) throw new IllegalArgumentException("Invalid customer identity");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero");
        if (durationMonths == null || durationMonths <= 0) throw new IllegalArgumentException("Duration must be greater than zero");
        if (channel == null) throw new IllegalArgumentException("Request channel is required");
        CreditRequest request = new CreditRequest();
        request.setReference("CR-" + UUID.randomUUID());
        request.setCustomerId(customerId);
        request.setAmount(amount);
        request.setDurationMonths(durationMonths);
        request.setChannel(channel);
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSubmittedAt(Instant.now());
        CreditRequest saved = repository.save(request);
        eventPublisher.publish(saved, CreditEvent.Type.REQUEST_SUBMITTED);
        return saved;
    }

    public List<CreditRequest> getRequestsForCustomer(Long customerId) {
        return repository.findByCustomerIdOrderBySubmittedAtDesc(customerId);
    }

    public List<CreditRequest> getAllRequests() {
        return repository.findAllByOrderBySubmittedAtDesc();
    }

    public CreditRequestAnalytics analytics() {
        var requests = getAllRequests();
        Instant monthStart = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1)
                .atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant nextMonth = monthStart.atZone(ZoneOffset.UTC).plusMonths(1).toInstant();
        var approvedThisMonth = requests.stream()
                .filter(request -> request.getStatus() == CreditRequestStatus.ACCEPTED)
                .filter(request -> request.getDecidedAt() != null
                        && !request.getDecidedAt().isBefore(monthStart)
                        && request.getDecidedAt().isBefore(nextMonth))
                .toList();
        return new CreditRequestAnalytics(
                requests.size(),
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.PENDING).count(),
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.ACCEPTED).count(),
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.REJECTED).count(),
                approvedThisMonth.size(),
                sumAmounts(requests),
                sumAmounts(approvedThisMonth));
    }

    private static java.math.BigDecimal sumAmounts(List<CreditRequest> requests) {
        return requests.stream().map(CreditRequest::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public CreditDashboard dashboard(LocalDate from, LocalDate to) {
        var requests = repository.findAllByOrderBySubmittedAtDesc().stream()
                .filter(request -> from == null || !request.getSubmittedAt().isBefore(from.atStartOfDay(ZoneOffset.UTC).toInstant()))
                .filter(request -> to == null || request.getSubmittedAt().isBefore(to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()))
                .toList();
        var decided = requests.stream().filter(request -> request.getDecidedAt() != null).toList();
        double averageHours = decided.isEmpty() ? 0 : decided.stream()
                .mapToLong(request -> Duration.between(request.getSubmittedAt(), request.getDecidedAt()).toMillis())
                .average().orElse(0) / 3_600_000.0;
        return new CreditDashboard(
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.PENDING).count(),
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.ACCEPTED).count(),
                requests.stream().filter(request -> request.getStatus() == CreditRequestStatus.REJECTED).count(),
                averageHours);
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
        CreditRequest saved = repository.save(request);
        eventPublisher.publish(saved, CreditEvent.Type.REQUEST_DECIDED);
        return saved;
    }
}
