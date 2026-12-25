package net.sdia.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "telegram_accounts")
public class TelegramAccount {
    @Id
    private Long telegramUserId;
    @Column(unique = true)
    private Long customerId;

    protected TelegramAccount() {}

    public TelegramAccount(Long telegramUserId, Long customerId) {
        this.telegramUserId = telegramUserId;
        this.customerId = customerId;
    }

    public Long getTelegramUserId() { return telegramUserId; }
    public Long getCustomerId() { return customerId; }
}
