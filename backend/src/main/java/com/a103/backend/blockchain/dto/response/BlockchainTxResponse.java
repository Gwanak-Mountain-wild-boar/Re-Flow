package com.a103.backend.blockchain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BlockchainTxResponse {
    private boolean success;
    private String txHash;
    private Long id; // Generic ID for returns like donationId, spendId, settlementId, etc.
    private String error;

    public static BlockchainTxResponse success(String txHash) {
        return new BlockchainTxResponse(true, txHash, null, null);
    }

    public static BlockchainTxResponse success(String txHash, Long id) {
        return new BlockchainTxResponse(true, txHash, id, null);
    }

    public static BlockchainTxResponse fail(String error) {
        return new BlockchainTxResponse(false, null, null, error);
    }
}
