package net.sdia.app.ebankbot.telegram;

import net.sdia.app.ebankbot.mcp.CreditMcpClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TelegramCreditFlow {
    private final CreditMcpClient mcp;
    private final ConcurrentHashMap<Long, Draft> drafts = new ConcurrentHashMap<>();

    public TelegramCreditFlow(CreditMcpClient mcp) {
        this.mcp = mcp;
    }

    public String link(long telegramUserId, String code) {
        try {
            return mcp.linkTelegramAccount(code, telegramUserId);
        } catch (RuntimeException error) {
            return "Could not link this account. Generate a fresh code in Angular and try again.";
        }
    }

    public boolean isLinked(long telegramUserId) {
        return mcp.isLinked(telegramUserId);
    }

    public boolean hasDraft(long telegramUserId) {
        return drafts.containsKey(telegramUserId);
    }

    public String handle(long telegramUserId, String message) {
        String text = message.trim();
        if (text.equalsIgnoreCase("/status")) {
            if (!mcp.isLinked(telegramUserId)) return linkInstruction();
            try {
                return mcp.getMyCreditRequests(telegramUserId);
            } catch (RuntimeException error) {
                return "Could not load your credit requests. Try /status again.";
            }
        }
        if (text.equalsIgnoreCase("/credit")) {
            if (!mcp.isLinked(telegramUserId)) return linkInstruction();
            drafts.put(telegramUserId, new Draft());
            return "Enter the credit amount.";
        }
        Draft draft = drafts.get(telegramUserId);
        if (draft == null) return "Send /credit to start a credit request.";
        if (text.equalsIgnoreCase("CANCEL")) {
            drafts.remove(telegramUserId);
            return "Credit request cancelled. Nothing was submitted.";
        }
        if (draft.amount == null) {
            try {
                BigDecimal amount = new BigDecimal(text.replace(",", ""));
                if (amount.signum() <= 0) return "Amount must be greater than zero. Enter the credit amount.";
                draft.amount = amount;
                return "Enter the credit duration in months.";
            } catch (NumberFormatException error) {
                return "Enter a valid amount greater than zero.";
            }
        }
        if (draft.durationMonths == null) {
            try {
                int duration = Integer.parseInt(text);
                if (duration <= 0) return "Duration must be greater than zero. Enter months.";
                draft.durationMonths = duration;
                return "Review your request: amount " + NumberFormat.getNumberInstance(Locale.US).format(draft.amount)
                        + ", duration " + duration + " months. Send CONFIRM to submit or CANCEL to stop.";
            } catch (NumberFormatException error) {
                return "Enter the duration as a positive number of months.";
            }
        }
        if (!text.equalsIgnoreCase("CONFIRM")) return "Send CONFIRM to submit or CANCEL to stop.";
        drafts.remove(telegramUserId);
        try {
            return mcp.submitCreditRequest(telegramUserId, draft.amount, draft.durationMonths);
        } catch (RuntimeException error) {
            return "Submission could not be confirmed. Check your Angular request list before trying again.";
        }
    }

    public static String linkInstruction() {
        return "First sign in to E-Bank in Angular, generate a Telegram link code on Credit requests, then send /link CODE here.";
    }

    private static class Draft {
        private BigDecimal amount;
        private Integer durationMonths;
    }
}
