package net.sdia.creditservice.repositories;

import net.sdia.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteByCustomerId(Long customerId);
}
