package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.TelegramAccount;
import net.sdia.creditservice.entities.TelegramLinkCode;
import net.sdia.creditservice.repositories.TelegramAccountRepository;
import net.sdia.creditservice.repositories.TelegramLinkCodeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelegramLinkServiceTest {
    @Mock TelegramLinkCodeRepository codeRepository;
    @Mock TelegramAccountRepository accountRepository;
    @InjectMocks TelegramLinkService service;

    @Test
    void createsExpiringCodeForAuthenticatedCustomer() {
        when(codeRepository.save(any(TelegramLinkCode.class))).thenAnswer(call -> call.getArgument(0));

        var link = service.createCode(1L);

        assertEquals(12, link.code().length());
        assertTrue(link.expiresAt().isAfter(Instant.now()));
        verify(codeRepository).deleteByCustomerId(1L);
    }

    @Test
    void consumesCodeAndLinksTelegramUserToCustomerOnce() {
        TelegramLinkCode code = new TelegramLinkCode("ABC123DEF456", 1L, Instant.now().plusSeconds(60));
        when(codeRepository.findById(code.getCode())).thenReturn(Optional.of(code));
        when(accountRepository.findByTelegramUserId(77L)).thenReturn(Optional.empty());
        when(accountRepository.findByCustomerId(1L)).thenReturn(Optional.empty());

        assertEquals(1L, service.linkTelegramAccount(code.getCode(), 77L));

        verify(accountRepository).save(any(TelegramAccount.class));
        verify(codeRepository).delete(code);
    }

    @Test
    void rejectsExpiredCodeAndTelegramUserAlreadyBoundToAnotherCustomer() {
        TelegramLinkCode expired = new TelegramLinkCode("ABC123DEF456", 1L, Instant.now().minusSeconds(1));
        when(codeRepository.findById(expired.getCode())).thenReturn(Optional.of(expired));
        assertThrows(IllegalArgumentException.class, () -> service.linkTelegramAccount(expired.getCode(), 77L));

        TelegramLinkCode valid = new TelegramLinkCode("DEF456ABC123", 2L, Instant.now().plusSeconds(60));
        when(codeRepository.findById(valid.getCode())).thenReturn(Optional.of(valid));
        when(accountRepository.findByTelegramUserId(77L)).thenReturn(Optional.of(new TelegramAccount(77L, 1L)));
        assertThrows(IllegalStateException.class, () -> service.linkTelegramAccount(valid.getCode(), 77L));
    }
}
