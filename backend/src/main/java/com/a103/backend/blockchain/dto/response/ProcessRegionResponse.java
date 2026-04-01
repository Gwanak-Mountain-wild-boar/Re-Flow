package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProcessRegionResponse {
    private Events events;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Events {
        private RegionDistributedEvent RegionDistributed;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegionDistributedEvent {
        private long regionId;
        private long totalAmount;
        private long perPerson;
        private long leftoverAmount;
    }
}
