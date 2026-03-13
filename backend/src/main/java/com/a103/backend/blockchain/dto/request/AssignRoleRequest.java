package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class AssignRoleRequest {
    @Schema(description = "지갑 주소", example = "0xWalletAddress")
    private String address;
    @Schema(description = "역할 ID (1:DONOR, 2:BENEFICIARY, 3:STORE)", example = "1")
    private int roleId;
}