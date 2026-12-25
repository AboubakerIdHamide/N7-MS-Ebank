package net.sdia.creditservice.repositories;

import net.sdia.creditservice.entities.TelegramAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountRepository extends JpaRepository<TelegramAccount, Long> {
    Optional<TelegramAccount> findByTelegramUserId(Long telegramUserId);
    Optional<TelegramAccount> findByCustomerId(Long customerId);
}
