package net.sdia.creditservice.services;

import java.math.BigDecimal;

public record CreditRequestAnalytics(
        long totalRequests,
        long pendingRequests,
        long approvedRequests,
        long rejectedRequests,
        long approvedThisMonth,
        BigDecimal totalRequestedAmount,
        BigDecimal approvedAmountThisMonth) {}
