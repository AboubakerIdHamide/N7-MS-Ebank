package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequestChannel;
import org.springframework.stereotype.Component;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;

import java.math.BigDecimal;

@Component
public class CreditRequestMcpTools {
    private final CreditRequestService creditRequests;
    private final TelegramLinkService telegramLinks;

    public CreditRequestMcpTools(CreditRequestService creditRequests, TelegramLinkService telegramLinks) {
        this.creditRequests = creditRequests;
        this.telegramLinks = telegramLinks;
    }

    @McpTool(description = "Link a private Telegram user to the E-Bank client who created a one-time code in Angular")
    public String linkTelegramAccount(
            @McpToolParam(description = "One-time code generated in the authenticated Angular credit page") String code,
            @McpToolParam(description = "Telegram numeric user ID from the private chat") Long telegramUserId) {
        Long customerId = telegramLinks.linkTelegramAccount(code, telegramUserId);
        return "Linked Telegram account to E-Bank customer " + customerId;
    }

    @McpTool(description = "Check whether a Telegram user is linked to an E-Bank client")
    public boolean isTelegramLinked(
            @McpToolParam(description = "Telegram numeric user ID from the private chat") Long telegramUserId) {
        return telegramLinks.isLinked(telegramUserId);
    }

    @McpTool(description = "Submit a credit request after the linked Telegram user explicitly confirmed its amount and duration")
    public String submitCreditRequest(
            @McpToolParam(description = "Telegram numeric user ID from the private chat") Long telegramUserId,
            @McpToolParam(description = "Credit amount greater than zero") BigDecimal amount,
            @McpToolParam(description = "Credit duration in months greater than zero") Integer durationMonths) {
        Long customerId = telegramLinks.customerIdForTelegram(telegramUserId);
        var request = creditRequests.createRequest(customerId, amount, durationMonths, CreditRequestChannel.TELEGRAM);
        return "Credit request " + request.getReference() + " created with status PENDING";
    }
}
