package com.a103.backend.fds.dto.response;

import java.util.List;

public record FdsAnalyzeResponse(
        String period,
        int analyzedCount,
        List<FdsResult> results
) {
    public record FdsResult(
            long transactionId,
            String action,
            int actionId,
            double riskScore
    ) {}
}
