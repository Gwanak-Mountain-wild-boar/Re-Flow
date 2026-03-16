package com.a103.backend.blockchain.controller;

import com.a103.backend.blockchain.dto.request.*;
import com.a103.backend.blockchain.dto.response.*;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigInteger;

@Slf4j
@Tag(name = "Blockchain Internal API", description = "블록체인 스마트 컨트랙트 제어용 내부 API")
@RestController
@RequestMapping("/blockchain")
@RequiredArgsConstructor
public class BlockchainController {

    private final BlockchainManagerService blockchainService;

    // ==========================================
    // 지갑 관리
    // ==========================================

    @Operation(summary = "수탁형 지갑(주소) 발급", description = "블록체인 지갑(PrivateKey/Address) 생성")
    @PostMapping("/wallet/create")
    public ResponseEntity<WalletResponse> createWallet() {
        try {
            String[] keyPair = blockchainService.createCustodialWallet();
            return ResponseEntity.ok(new WalletResponse(keyPair[0], keyPair[1]));
        } catch (Exception e) {
            log.error("Wallet Creation Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "지갑 역할 부여 (setRole)", description = "지갑에 역할(1:DONOR, 2:BENEFICIARY, 3:MERCHANT) 부여")
    @PostMapping("/wallet/role")
    public ResponseEntity<BlockchainTxResponse> assignRole(@RequestBody AssignRoleRequest req) {
        try {
            String txHash = blockchainService.assignRole(req.getAccount(), req.getRole());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Role Assignment Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "토큰 발급 (buyDonationToken)", description = "기부자의 지갑에 토큰 발행")
    @PostMapping("/mint")
    public ResponseEntity<MintTokenResponse> mintTokens(@RequestBody MintRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.buyDonationToken(req.getDonor(), new BigInteger(req.getAmount())));
        } catch (Exception e) {
            log.error("Minting Error", e);
            return ResponseEntity.internalServerError().body(MintTokenResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역에 기부 (donateToRegion)", description = "기부자가 특정 지역 풀로 토큰 기부")
    @PostMapping("/donate/region")
    public ResponseEntity<DonateTxResponse> donateToRegion(@RequestBody DonateRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.donateToRegion(req.getDonor(), req.getRegionId(), new BigInteger(req.getAmount())));
        } catch (Exception e) {
            log.error("Donate Error", e);
            return ResponseEntity.internalServerError().body(DonateTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "토큰 결제 (spendAtStore)", description = "수혜자가 상점에서 토큰 결제")
    @PostMapping("/spend")
    public ResponseEntity<SpendTxResponse> authorizeSpend(@RequestBody SpendRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.authorizeSpend(req.getBeneficiary(), req.getRegionId(), req.getStore(), new BigInteger(req.getAmount())));
        } catch (Exception e) {
            log.error("Spend Error", e);
            return ResponseEntity.internalServerError().body(SpendTxResponse.fail(null, e.getMessage()));
        }
    }

    @Operation(summary = "토큰 현금화 소각 처리 (paySettlement)", description = "승인된 정산 요청을 소각 처리")
    @PostMapping("/settlement")
    public ResponseEntity<SettlementTxResponse> paySettlement(@RequestBody SettlementRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.paySettlement(Long.parseLong(req.getSettlementId())));
        } catch (Exception e) {
            log.error("Settlement Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "기부자 토큰 보유량 조회 (balanceOf)", description = "기부자의 ERC-20 토큰 잔액 조회")
    @GetMapping("/balance/{address}")
    public ResponseEntity<BalanceResponse> getBalance(
            @Parameter(description = "조회할 기부자 지갑 주소", example = "0xDonorWallet")
            @PathVariable String address) {
        try {
            BigInteger balance = blockchainService.getDonorBalance(address);
            return ResponseEntity.ok(new BalanceResponse(balance.longValue()));
        } catch (Exception e) {
            log.error("Balance Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "상점 토큰 보유량 조회 (merchantAccrued)", description = "상점에 쌓인 토큰 금액 조회")
    @GetMapping("/merchant/{address}/accrued")
    public ResponseEntity<StoreAccruedResponse> getStoreAccrued(
            @Parameter(description = "조회할 상점(merchant) 지갑 주소", example = "0xMerchantWallet")
            @PathVariable String address) {
        try {
            BigInteger balance = blockchainService.getStoreAccrued(address);
            return ResponseEntity.ok(new StoreAccruedResponse(balance.longValue()));
        } catch (Exception e) {
            log.error("Store Accrued Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "지역 풀 초기화", description = "특정 지역의 기부 풀을 초기화하고 최소 목표액을 설정합니다.")
    @PostMapping("/region/setup")
    public ResponseEntity<BlockchainTxResponse> setupRegionPool(@RequestBody SetupRegionPoolRequest req) {
        try {
            String txHash = blockchainService.setupRegionPool(req.getRegionId(), new BigInteger(req.getMinThreshold()));
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Setup Region Pool Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역 기부 취소 (cancelRegionDonation)", description = "PENDING 상태 기부를 취소하고 토큰 환불")
    @PostMapping("/donate/region/cancel")
    public ResponseEntity<CancelDonationResponse> cancelRegionDonation(@RequestBody CancelRegionDonationRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.cancelRegionDonation(req.getDonationId()));
        } catch (Exception e) {
            log.error("Cancel Region Donation Error", e);
            return ResponseEntity.internalServerError().body(CancelDonationResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역 기금 확정 (confirmRegionDonation)", description = "기부를 확정하고 지역 풀 잔액에 포함")
    @PostMapping("/donate/region/confirm")
    public ResponseEntity<ConfirmDonationResponse> confirmRegionDonation(@RequestBody ConfirmRegionDonationRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.confirmRegionDonation(req.getDonationId()));
        } catch (Exception e) {
            log.error("Confirm Region Donation Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "토큰 결제 취소 (cancelSpend)", description = "완료된 결제를 취소하고 수혜자 잔액 복구")
    @PostMapping("/spend/cancel")
    public ResponseEntity<CancelSpendResponse> cancelSpend(@RequestBody CancelSpendRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.cancelSpend(req.getSpendId()));
        } catch (Exception e) {
            log.error("Cancel Spend Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "운영사 1/N 분배 (processRegion)", description = "지역 풀 기부금을 수혜자들에게 균등 분배")
    @PostMapping("/region/process")
    public ResponseEntity<ProcessRegionResponse> processRegion(@RequestBody ProcessRegionRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.processRegion(req.getRegionId(), req.getBeneficiaries(), new BigInteger(req.getExpiresAt())));
        } catch (Exception e) {
            log.error("Process Region Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "월말 스토어 환급 요청 (requestSettlement)", description = "상점이 누적 토큰 정산을 요청")
    @PostMapping("/settlement/request")
    public ResponseEntity<RequestSettlementResponse> requestSettlement(@RequestBody RequestSettlementRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.requestSettlement(req.getMerchant(), new BigInteger(req.getAmount())));
        } catch (Exception e) {
            log.error("Request Settlement Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "운영사 환급 승인 (approveSettlement)", description = "상점 정산 요청을 승인 처리")
    @PostMapping("/settlement/approve")
    public ResponseEntity<SettlementTxResponse> approveSettlement(@RequestBody ApproveSettlementRequest req) {
        try {
            return ResponseEntity.ok(blockchainService.approveSettlement(req.getSettlementId()));
        } catch (Exception e) {
            log.error("Approve Settlement Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "수혜자 토큰 보유량 조회 (allocations)", description = "수혜자의 지역별 배분 현황 조회")
    @GetMapping("/allocations/{regionId}/{beneficiaryAddress}")
    public ResponseEntity<AllocationResponse> getAllocation(
            @PathVariable long regionId,
            @PathVariable String beneficiaryAddress) {
        try {
            AllocationResponse response = blockchainService.getAllocation(regionId, beneficiaryAddress);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Get Allocation Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "모금 집계 (regionPools)", description = "특정 지역 풀 상태 전체 조회")
    @GetMapping("/regionPools/{regionId}")
    public ResponseEntity<RegionPoolResponse> getRegionPool(
            @PathVariable long regionId) {
        try {
            RegionPoolResponse response = blockchainService.getRegionPool(regionId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Get Region Pool Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "토큰 통계 조회", description = "전체 토큰 발급량(Total Minted) 및 환급/소각된 토큰량(Total Burned), 현재 활성 유통량(Current Supply)을 조회합니다.")
    @GetMapping("/stats")
    public ResponseEntity<TokenStatsResponse> getTokenStats() {
        try {
            TokenStatsResponse stats = blockchainService.getTokenStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Get Token Stats Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

}