package net.sdia.creditservice.services;

import net.sdia.creditservice.entities.CreditRequestChannel;
import net.sdia.creditservice.entities.CreditRequest;
import org.springframework.stereotype.Component;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class CreditRequestMcpTools {
    private static final DateTimeFormatter REQUEST_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);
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

    @McpTool(description = "List credit requests owned by the client linked to this private Telegram user")
    public String getMyCreditRequests(
            @McpToolParam(description = "Telegram numeric user ID from the private chat") Long telegramUserId) {
        Long customerId = telegramLinks.customerIdForTelegram(telegramUserId);
        var requests = creditRequests.getRequestsForCustomer(customerId);
        if (requests.isEmpty()) return "You have no credit requests yet.";
        return "Your credit requests (" + requests.size() + "):\n\n" + requests.stream()
                .map(this::formatRequest)
                .collect(Collectors.joining("\n\n"));
    }

    @McpTool(description = "Summarize all credit requests with total, pending, approved, rejected counts, and total requested amount")
    public String getCreditRequestSummary() {
        var summary = creditRequests.analytics();
        return "Credit request summary\n"
                + "Total requests: " + summary.totalRequests() + "\n"
                + "Pending: " + summary.pendingRequests() + "\n"
                + "Approved: " + summary.approvedRequests() + "\n"
                + "Rejected: " + summary.rejectedRequests() + "\n"
                + "Total requested amount: " + money(summary.totalRequestedAmount());
    }

    @McpTool(description = "Count credit requests approved during the current UTC calendar month and total their approved amount")
    public String getApprovedRequestsThisMonth() {
        var summary = creditRequests.analytics();
        return "Approved this month (UTC): " + summary.approvedThisMonth() + "\n"
                + "Approved amount this month: " + money(summary.approvedAmountThisMonth());
    }

    private String formatRequest(CreditRequest request) {
        String status = switch (request.getStatus()) {
            case ACCEPTED -> "Approved";
            case REJECTED -> "Declined";
            case PENDING -> "Pending review";
        };
        String channel = request.getChannel() == null ? "Unknown" : request.getChannel().name().toLowerCase(Locale.ROOT);
        String details = "• " + request.getReference() + "\n"
                + "Status: " + status + "\n"
                + "Amount: " + money(request.getAmount()) + "\n"
                + "Term: " + request.getDurationMonths() + " months\n"
                + "Channel: " + channel + "\n"
                + "Submitted: " + REQUEST_DATE.format(request.getSubmittedAt());
        if (request.getDecisionReason() != null && !request.getDecisionReason().isBlank()) {
            details += "\nDecision: " + request.getDecisionReason();
        }
        return details;
    }

    private static String money(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f", amount);
    }
}
