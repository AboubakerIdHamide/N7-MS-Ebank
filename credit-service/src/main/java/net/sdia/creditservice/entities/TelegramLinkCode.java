package net.sdia.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "telegram_link_codes")
public class TelegramLinkCode {
    @Id
    private String code;
    private Long customerId;
    private Instant expiresAt;

    protected TelegramLinkCode() {}

    public TelegramLinkCode(String code, Long customerId, Instant expiresAt) {
        this.code = code;
        this.customerId = customerId;
        this.expiresAt = expiresAt;
    }

    public String getCode() { return code; }
    public Long getCustomerId() { return customerId; }
    public Instant getExpiresAt() { return expiresAt; }
}
