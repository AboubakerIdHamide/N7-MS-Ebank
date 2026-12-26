package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestChannel;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.events.CreditEvent;
import net.sdia.creditservice.events.CreditRequestEventPublisher;
import net.sdia.creditservice.repositories.CreditRequestRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.demo-seed.enabled", havingValue = "true")
public class DemoCreditRequestSeeder implements CommandLineRunner {
    private final CreditRequestRepository repository;
    private final CreditRequestEventPublisher eventPublisher;

    public DemoCreditRequestSeeder(CreditRequestRepository repository, CreditRequestEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void run(String... args) {
        var seeds = List.of(
                seed("DEMO-CR-1001", 1L, "45000.00", 40, CreditRequestStatus.ACCEPTED,
                        "Stable income and a balanced repayment term.", 1, 2),
                seed("DEMO-CR-4001", 4L, "60000.00", 48, CreditRequestStatus.ACCEPTED,
                        "Income documents verified.", 3, 5),
                seed("DEMO-CR-4002", 4L, "85000.00", 36, CreditRequestStatus.PENDING, null, 0, 0),
                seed("DEMO-CR-5001", 5L, "23000.00", 23, CreditRequestStatus.REJECTED,
                        "The requested repayment period is too short for this amount.", 8, 10),
                seed("DEMO-CR-5002", 5L, "120000.00", 60, CreditRequestStatus.PENDING, null, 0, 0),
                seed("DEMO-CR-6001", 6L, "72000.00", 48, CreditRequestStatus.ACCEPTED,
                        "Affordability check passed.", 12, 14),
                seed("DEMO-CR-6002", 6L, "36000.00", 24, CreditRequestStatus.PENDING, null, 0, 0));

        for (var seed : seeds) {
            if (repository.existsByReference(seed.reference())) continue;
            CreditRequest request = new CreditRequest();
            request.setReference(seed.reference());
            request.setCustomerId(seed.customerId());
            request.setAmount(new BigDecimal(seed.amount()));
            request.setDurationMonths(seed.durationMonths());
            request.setChannel(CreditRequestChannel.ANGULAR);
            request.setStatus(seed.status());
            request.setSubmittedAt(seed.submittedAt());
            request.setDecisionReason(seed.decisionReason());
            request.setDecidedAt(seed.decidedAt());
            CreditRequest saved = repository.save(request);
            if (saved.getStatus() != CreditRequestStatus.PENDING) {
                eventPublisher.publish(saved, CreditEvent.Type.REQUEST_DECIDED);
            }
        }
    }

    private static Seed seed(String reference, Long customerId, String amount, int months,
                             CreditRequestStatus status, String reason, int submittedDay, int decidedDay) {
        Instant submittedAt = status == CreditRequestStatus.PENDING
                ? Instant.now().minusSeconds(86_400)
                : dateInCurrentMonth(submittedDay);
        Instant decidedAt = status == CreditRequestStatus.PENDING ? null : dateInCurrentMonth(decidedDay);
        return new Seed(reference, customerId, amount, months, status, reason, submittedAt, decidedAt);
    }

    private static Instant dateInCurrentMonth(int requestedDay) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        int day = Math.min(Math.max(requestedDay, 1), today.getDayOfMonth());
        return today.withDayOfMonth(day).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private record Seed(String reference, Long customerId, String amount, int durationMonths,
                        CreditRequestStatus status, String decisionReason, Instant submittedAt, Instant decidedAt) {}
}
