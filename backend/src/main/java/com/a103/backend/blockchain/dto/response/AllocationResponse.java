package com.a103.backend.blockchain.dto.response;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AllocationResponse {
    @Schema(description = "수혜자 지갑 주소")
    private String beneficiaryAddress;
    @Schema(description = "할당된 지역 ID")
    private long regionId;
    @Schema(description = "사용 가능 잔액")
    private String availableBalance;
}