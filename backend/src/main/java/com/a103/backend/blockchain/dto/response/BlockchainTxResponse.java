package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BlockchainTxResponse {
    private boolean status;
    private String transactionHash;
    private String error;

    public static BlockchainTxResponse success(String txHash) {
        BlockchainTxResponse r = new BlockchainTxResponse();
        r.status = true;
        r.transactionHash = txHash;
        return r;
    }

    public static BlockchainTxResponse fail(String error) {
        BlockchainTxResponse r = new BlockchainTxResponse();
        r.status = false;
        r.error = error;
        return r;
    }
}
