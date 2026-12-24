package net.sdia.ebankservice.web;

import net.sdia.ebankservice.entities.BankAccount;
import net.sdia.ebankservice.services.EBankService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/accounts")
public class BankAccountRestController {
    private final EBankService eBankService;

    public BankAccountRestController(EBankService eBankService) {
        this.eBankService = eBankService;
    }

    @GetMapping
    public List<BankAccount> getAllAccounts(@AuthenticationPrincipal Jwt jwt) {
        java.util.Map<String, Object> realm = jwt.getClaim("realm_access");
        if (realm != null && realm.get("roles") instanceof java.util.Collection<?> roles && roles.contains("ADVISER")) {
            return eBankService.getAllAccounts();
        }
        String customerId = jwt.getClaimAsString("customer_id");
        if (customerId == null || !customerId.matches("[0-9]+")) {
            throw new org.springframework.security.access.AccessDeniedException("Customer identity is missing");
        }
        return eBankService.getAccountsByCustomerId(Long.valueOf(customerId));
    }

    @org.springframework.security.access.prepost.PostAuthorize("hasAuthority('ADVISER') or (returnObject.isPresent() and returnObject.get().customerId.toString() == authentication.token.getClaimAsString('customer_id'))")
    @GetMapping("/{id}")
    public Optional<BankAccount> getAccount(@PathVariable String id) {
        return eBankService.getAccount(id);
    }

    @PreAuthorize("hasAuthority('ADVISER') or #customerId.toString() == authentication.token.getClaimAsString('customer_id')")
    @GetMapping("/customer/{customerId}")
    public List<BankAccount> getAccountsByCustomer(@PathVariable Long customerId) {
        return eBankService.getAccountsByCustomerId(customerId);
    }

    @PreAuthorize("hasAuthority('ADVISER')")
    @PostMapping
    public BankAccount saveAccount(@RequestBody BankAccount bankAccount) {
        return eBankService.saveAccount(bankAccount);
    }
}
