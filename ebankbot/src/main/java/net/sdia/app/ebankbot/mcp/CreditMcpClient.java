package net.sdia.app.ebankbot.mcp;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CreditMcpClient {
    private final List<McpSyncClient> clients;

    public CreditMcpClient(List<McpSyncClient> clients) {
        this.clients = clients;
    }

    public String linkTelegramAccount(String code, Long telegramUserId) {
        return call("linkTelegramAccount", Map.of("code", code, "telegramUserId", telegramUserId));
    }

    public boolean isLinked(Long telegramUserId) {
        String result = call("isTelegramLinked", Map.of("telegramUserId", telegramUserId));
        return Boolean.parseBoolean(result) || "LINKED".equalsIgnoreCase(result);
    }

    public String submitCreditRequest(Long telegramUserId, BigDecimal amount, Integer durationMonths) {
        return call("submitCreditRequest", Map.of(
                "telegramUserId", telegramUserId, "amount", amount, "durationMonths", durationMonths));
    }

    public String getMyCreditRequests(Long telegramUserId) {
        return call("getMyCreditRequests", Map.of("telegramUserId", telegramUserId));
    }

    private String call(String toolName, Map<String, Object> arguments) {
        McpSyncClient client = clients.stream()
                .filter(candidate -> candidate.listTools().tools().stream().anyMatch(tool -> tool.name().equals(toolName)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Credit MCP tool is not available: " + toolName));
        McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException(result.content().toString());
        }
        String text = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .collect(Collectors.joining("\n"));
        return text.isBlank() ? String.valueOf(result.structuredContent()) : text;
    }
}
