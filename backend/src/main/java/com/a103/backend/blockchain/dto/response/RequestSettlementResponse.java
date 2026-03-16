package com.a103.backend.blockchain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestSettlementResponse {
    private long settlementId;
    private String merchant;
    private long amount;
}
