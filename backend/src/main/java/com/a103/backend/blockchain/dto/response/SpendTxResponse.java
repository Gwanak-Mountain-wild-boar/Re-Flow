package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpendTxResponse {
    private boolean status;
    private String transactionHash;
    private Events events;
    private String error;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Events {
        private SpentEvent Spent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SpentEvent {
        private long spendId;
        private String beneficiary;
        private String store;
        private long regionId;
        private long amount;
    }

    public static SpendTxResponse success(String txHash, long spendId, String beneficiary, String store,
                                          long regionId, long amount) {
        SpendTxResponse r = new SpendTxResponse();
        r.status = true;
        r.transactionHash = txHash;
        r.events = new Events(new SpentEvent(spendId, beneficiary, store, regionId, amount));
        return r;
    }

    public static SpendTxResponse fail(String txHash, String error) {
        SpendTxResponse r = new SpendTxResponse();
        r.status = false;
        r.transactionHash = txHash;
        r.error = error;
        return r;
    }
}
