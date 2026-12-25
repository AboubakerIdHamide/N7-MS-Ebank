package net.sdia.app.ebankbot.telegram;

import net.sdia.app.ebankbot.mcp.CreditMcpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelegramCreditFlowTest {
    @Mock CreditMcpClient mcp;
    @InjectMocks TelegramCreditFlow flow;

    @Test
    void cancelledCreditDraftNeverCallsSubmissionTool() {
        when(mcp.isLinked(73L)).thenReturn(true);

        flow.handle(73L, "/credit");
        flow.handle(73L, "80000");
        String summary = flow.handle(73L, "24");
        flow.handle(73L, "CANCEL");

        assertTrue(summary.contains("80,000"));
        assertFalse(flow.hasDraft(73L));
        verify(mcp, never()).submitCreditRequest(anyLong(), any(), anyInt());
    }

    @Test
    void submitsOnlyAfterExplicitConfirmation() {
        when(mcp.isLinked(73L)).thenReturn(true);
        when(mcp.submitCreditRequest(73L, new BigDecimal("80000"), 24)).thenReturn("Credit request CR-demo created with status PENDING");

        flow.handle(73L, "/credit");
        flow.handle(73L, "80000");
        flow.handle(73L, "24");
        verify(mcp, never()).submitCreditRequest(anyLong(), any(BigDecimal.class), anyInt());

        String response = flow.handle(73L, "CONFIRM");

        assertTrue(response.contains("CR-demo"));
        verify(mcp).submitCreditRequest(73L, new BigDecimal("80000"), 24);
        assertFalse(flow.hasDraft(73L));
    }

    @Test
    void statusCommandReturnsOnlyTheLinkedUsersRequests() {
        when(mcp.isLinked(73L)).thenReturn(true);
        when(mcp.getMyCreditRequests(73L)).thenReturn("CR-demo | ACCEPTED | 80000 | 24 months");

        String response = flow.handle(73L, "/status");

        assertTrue(response.contains("CR-demo"));
        assertTrue(response.contains("ACCEPTED"));
        verify(mcp).getMyCreditRequests(73L);
    }

    @Test
    void statusCommandRequiresTelegramLink() {
        when(mcp.isLinked(73L)).thenReturn(false);

        String response = flow.handle(73L, "/status");

        assertTrue(response.contains("generate a Telegram link code"));
        verify(mcp, never()).getMyCreditRequests(anyLong());
    }
}
