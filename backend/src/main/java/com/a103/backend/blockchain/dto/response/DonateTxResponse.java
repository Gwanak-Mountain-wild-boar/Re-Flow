package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DonateTxResponse {
    private boolean status;
    private String transactionHash;
    private Events events;
    private String error;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Events {
        private DonatedToRegionEvent DonatedToRegion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DonatedToRegionEvent {
        private long donationId;
        private String donor;
        private long regionId;
        private long amount;
    }

    public static DonateTxResponse success(String txHash, long donationId, String donor, long regionId, long amount) {
        DonateTxResponse r = new DonateTxResponse();
        r.status = true;
        r.transactionHash = txHash;
        r.events = new Events(new DonatedToRegionEvent(donationId, donor, regionId, amount));
        return r;
    }

    public static DonateTxResponse fail(String error) {
        DonateTxResponse r = new DonateTxResponse();
        r.status = false;
        r.error = error;
        return r;
    }
}
