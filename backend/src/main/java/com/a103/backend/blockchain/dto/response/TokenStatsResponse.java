package com.a103.backend.blockchain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TokenStatsResponse {
    private String totalMinted;
    private String totalBurned;
    private String currentSupply;
}