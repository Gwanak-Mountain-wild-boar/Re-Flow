package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;
@Data
public class ProcessRegionRequest {
    @Schema(description = "지역 ID", example = "101")
    private long regionId;
    @Schema(description = "수혜자 지갑 주소 목록")
    private List<String> beneficiaries;
    @Schema(description = "사용 만료 기한 (Timestamp)", example = "1735689600")
    private String expiresAt;
}