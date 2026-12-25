package net.sdia.creditservice.services;

public record CreditDashboard(long pending, long accepted, long rejected, double averageDecisionHours) {}
