package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MintTokenResponse {
    private boolean status;
    private String transactionHash;
    private Events events;
    private String error;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Events {
        private DonationTokenPurchasedEvent DonationTokenPurchased;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DonationTokenPurchasedEvent {
        private String donor;
        private long coinAmount;
        private long tokenAmount;
    }

    public static MintTokenResponse success(String txHash, String donor, long coinAmount, long tokenAmount) {
        MintTokenResponse r = new MintTokenResponse();
        r.status = true;
        r.transactionHash = txHash;
        r.events = new Events(new DonationTokenPurchasedEvent(donor, coinAmount, tokenAmount));
        return r;
    }

    public static MintTokenResponse fail(String error) {
        MintTokenResponse r = new MintTokenResponse();
        r.status = false;
        r.error = error;
        return r;
    }
}
