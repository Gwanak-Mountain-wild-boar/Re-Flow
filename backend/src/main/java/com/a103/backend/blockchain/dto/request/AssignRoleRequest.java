package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class AssignRoleRequest {
    @Schema(description = "토큰 지갑 주소", example = "0xUserWalletAddress")
    private String account;
    @Schema(description = "역할 (1: DONOR, 2: BENEFICIARY, 3: MERCHANT)", example = "1")
    private int role;
}