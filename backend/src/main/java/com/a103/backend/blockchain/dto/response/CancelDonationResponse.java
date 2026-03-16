package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CancelDonationResponse {
    private boolean status;
    private String transactionHash;
    private Events events;
    private String error;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Events {
        private RegionDonationCancelledEvent RegionDonationCancelled;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegionDonationCancelledEvent {
        private long donationId;
        private String donor;
    }

    public static CancelDonationResponse success(String txHash, long donationId, String donor) {
        CancelDonationResponse r = new CancelDonationResponse();
        r.status = true;
        r.transactionHash = txHash;
        r.events = new Events(new RegionDonationCancelledEvent(donationId, donor));
        return r;
    }

    public static CancelDonationResponse fail(String error) {
        CancelDonationResponse r = new CancelDonationResponse();
        r.status = false;
        r.error = error;
        return r;
    }
}
