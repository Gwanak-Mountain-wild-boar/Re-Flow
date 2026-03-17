package com.a103.backend.payment.service;

public interface AllocationQueryService {
    Long getAvailableBalance(Integer beneficiaryId);
    Long getMonthlyAllowance(Integer beneficiaryId, String period);
}