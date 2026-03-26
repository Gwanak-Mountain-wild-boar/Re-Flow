package com.a103.backend.region.dto.response;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RegionPaymentHistoryResponse {

    private int page;
    private int size;
    private long totalElements;
    private List<RegionPaymentHistoryItem> items;
}