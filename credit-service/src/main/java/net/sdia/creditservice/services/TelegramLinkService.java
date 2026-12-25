package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.TelegramAccount;
import net.sdia.creditservice.entities.TelegramLinkCode;
import net.sdia.creditservice.repositories.TelegramAccountRepository;
import net.sdia.creditservice.repositories.TelegramLinkCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TelegramLinkService {
    private final TelegramLinkCodeRepository codeRepository;
    private final TelegramAccountRepository accountRepository;

    public TelegramLinkService(TelegramLinkCodeRepository codeRepository, TelegramAccountRepository accountRepository) {
        this.codeRepository = codeRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public LinkCode createCode(Long customerId) {
        if (customerId == null || customerId <= 0) throw new IllegalArgumentException("Invalid customer identity");
        if (accountRepository.findByCustomerId(customerId).isPresent()) {
            throw new IllegalStateException("Client already has a linked Telegram account");
        }
        codeRepository.deleteByCustomerId(customerId);
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Instant expiresAt = Instant.now().plusSeconds(600);
        codeRepository.save(new TelegramLinkCode(code, customerId, expiresAt));
        return new LinkCode(code, expiresAt);
    }

    @Transactional
    public Long linkTelegramAccount(String rawCode, Long telegramUserId) {
        if (rawCode == null || telegramUserId == null || telegramUserId <= 0) {
            throw new IllegalArgumentException("Link code and Telegram user are required");
        }
        String code = rawCode.trim().toUpperCase();
        TelegramLinkCode linkCode = codeRepository.findById(code)
                .orElseThrow(() -> new IllegalArgumentException("Link code is invalid or expired"));
        if (!linkCode.getExpiresAt().isAfter(Instant.now())) {
            codeRepository.delete(linkCode);
            throw new IllegalArgumentException("Link code is invalid or expired");
        }
        accountRepository.findByTelegramUserId(telegramUserId).ifPresent(account -> {
            if (!account.getCustomerId().equals(linkCode.getCustomerId())) {
                throw new IllegalStateException("Telegram account is already linked to another client");
            }
        });
        accountRepository.findByCustomerId(linkCode.getCustomerId()).ifPresent(account -> {
            if (!account.getTelegramUserId().equals(telegramUserId)) {
                throw new IllegalStateException("Client already has a linked Telegram account");
            }
        });
        accountRepository.save(new TelegramAccount(telegramUserId, linkCode.getCustomerId()));
        codeRepository.delete(linkCode);
        return linkCode.getCustomerId();
    }

    public boolean isLinked(Long telegramUserId) {
        return accountRepository.existsById(telegramUserId);
    }

    public boolean isCustomerLinked(Long customerId) {
        return accountRepository.findByCustomerId(customerId).isPresent();
    }

    public Long customerIdForTelegram(Long telegramUserId) {
        return accountRepository.findByTelegramUserId(telegramUserId)
                .map(TelegramAccount::getCustomerId)
                .orElseThrow(() -> new IllegalArgumentException("Link this private Telegram account from Angular first"));
    }

    public record LinkCode(String code, Instant expiresAt) {}
}
