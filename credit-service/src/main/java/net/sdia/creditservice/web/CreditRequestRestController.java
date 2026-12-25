package net.sdia.creditservice.web;

import net.sdia.creditservice.entities.CreditRequest;
import net.sdia.creditservice.entities.CreditRequestStatus;
import net.sdia.creditservice.services.CreditRequestService;
import net.sdia.creditservice.services.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestRestController {
    private final CreditRequestService service;
    private final TelegramLinkService telegramLinkService;

    public CreditRequestRestController(CreditRequestService service, TelegramLinkService telegramLinkService) {
        this.service = service;
        this.telegramLinkService = telegramLinkService;
    }

    @PostMapping("/telegram-link")
    @PreAuthorize("hasAuthority('CLIENT')")
    public TelegramLinkService.LinkCode createTelegramLink(@AuthenticationPrincipal Jwt jwt) {
        return telegramLinkService.createCode(customerId(jwt));
    }

    @GetMapping("/telegram-link")
    @PreAuthorize("hasAuthority('CLIENT')")
    public boolean telegramLinked(@AuthenticationPrincipal Jwt jwt) {
        return telegramLinkService.isCustomerLinked(customerId(jwt));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('CLIENT', 'ADVISER')")
    public List<CreditRequest> getRequests(Authentication authentication, @AuthenticationPrincipal Jwt jwt) {
        if (authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ADVISER"))) {
            return service.getAllRequests();
        }
        return service.getRequestsForCustomer(customerId(jwt));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('ADVISER')")
    public net.sdia.creditservice.services.CreditDashboard dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "From date must not be after to date");
        }
        return service.dashboard(from, to);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest createRequest(@RequestBody CreateCreditRequest input, @AuthenticationPrincipal Jwt jwt) {
        if (input.amount() == null || input.durationMonths() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount and duration are required");
        }
        return service.createRequest(customerId(jwt), input.amount(), input.durationMonths());
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAuthority('ADVISER')")
    public CreditRequest decide(@PathVariable Long id, @RequestBody CreditDecision input) {
        return service.decide(id, input.status(), input.reason());
    }

    private Long customerId(Jwt jwt) {
        String value = jwt.getClaimAsString("customer_id");
        if (value == null || !value.matches("[0-9]+")) {
            throw new AccessDeniedException("Customer identity is missing");
        }
        return Long.valueOf(value);
    }

    public record CreateCreditRequest(BigDecimal amount, Integer durationMonths) {}
    public record CreditDecision(CreditRequestStatus status, String reason) {}
}
