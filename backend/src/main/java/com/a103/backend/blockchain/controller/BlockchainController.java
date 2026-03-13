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

/**
 * 백엔드 내부의 다른 마이크로 서비스들 (ex: 결제, 정산, 회원 등)에서
 * 블록체인 노드에 접근하기 위해 노출하는 내부용 (Internal) API 컨트롤러입니다.
 */
@Slf4j
@Tag(name = "Blockchain Internal API", description = "블록체인 스마트 컨트랙트 제어용 내부 API (타 도메인 서버에서 호출)")
@RestController
@RequestMapping("/api/blockchain")
@RequiredArgsConstructor
public class BlockchainController {

    private final BlockchainManagerService blockchainService;

    @Operation(summary = "논커스터디얼 지갑(주소) 발급", description = "서버에서 사용자를 대신해 블록체인 지갑(PrivateKey/Address)을 생성합니다. (결과를 DB에 안전하게 암호화하여 저장하세요)")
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

    @Operation(summary = "가상 지갑 역할 부여", description = "생성된 지갑에 플랫폼 스마트 컨트랙트 기반 역할(DONOR=1, BENEFICIARY=2, STORE=3)을 부여합니다.")
    @PostMapping("/wallet/role")
    public ResponseEntity<BlockchainTxResponse> assignRole(@RequestBody AssignRoleRequest req) {
        try {
            String txHash = blockchainService.assignRole(req.getAddress(), req.getRoleId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Role Assignment Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "FIAT 결제 기반 토큰 민팅", description = "결제 완료 후 기부자의 지갑에 해당하는 만큼의 토큰을 발행합니다.")
    @PostMapping("/mint")
    public ResponseEntity<BlockchainTxResponse> mintTokens(@RequestBody MintRequest req) {
        try {
            log.info("API 요청 수신: 토큰 민팅 - 대상: {}, 금액: {}", req.getToAddress(), req.getFiatAmount());
            String txHash = blockchainService.buyDonationTokenFIAT(req.getToAddress(), new BigInteger(req.getFiatAmount()));
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Minting Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역 기부 실행", description = "내부 원장 방식으로 기부자가 특정 지역 풀로 토큰을 기부합니다.")
    @PostMapping("/donate/region")
    public ResponseEntity<BlockchainTxResponse> donateToRegion(@RequestBody DonateRequest req) {
        try {
            BlockchainManagerService.TxResult result = blockchainService.donateToRegion(req.getPrivateKey(), req.getRegionId(), new BigInteger(req.getAmount()));
            return ResponseEntity.ok(BlockchainTxResponse.success(result.txHash, result.id));
        } catch (Exception e) {
            log.error("Donate Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "결제액 승인", description = "내부 원장 방식으로 상점에서 식사 후 결제 금액을 승인합니다.")
    @PostMapping("/spend")
    public ResponseEntity<BlockchainTxResponse> authorizeSpend(@RequestBody SpendRequest req) {
        try {
            BlockchainManagerService.TxResult result = blockchainService.authorizeSpend(req.getPrivateKey(), req.getStoreAddress(), req.getRegionId(), new BigInteger(req.getAmount()));
            return ResponseEntity.ok(BlockchainTxResponse.success(result.txHash, result.id));
        } catch (Exception e) {
            log.error("Spend Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "상점 오프체인 정산 처리", description = "오프체인 정산 완료 후 상점에 누적된 토큰을 소각합니다. (플랫폼 전용)")
    @PostMapping("/settlement")
    public ResponseEntity<BlockchainTxResponse> paySettlement(@RequestBody SettlementRequest req) {
        try {
            String txHash = blockchainService.paySettlement(req.getSettlementId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Settlement Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "사용자 토큰 잔액 조회", description = "특정 사용자의 ERC20 형태 기반 DonationToken 잔액을 조회합니다.")
    @GetMapping("/balance/{address}")
    public ResponseEntity<?> getBalance(
            @Parameter(description = "조회할 사용자의 지갑 주소", example = "0xYourWalletAddress") 
            @PathVariable String address) {
        try {
            BigInteger balance = blockchainService.getDonorBalance(address);
            return ResponseEntity.ok(new BalanceResponse(address, balance.toString()));
        } catch (Exception e) {
            log.error("Balance Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "상점 현재 정산 가능 대금 조회", description = "특정 상점이 보유한(정산 대기중인) 증빙 수량 잔액을 조회합니다.")
    @GetMapping("/store/{address}/accrued")
    public ResponseEntity<?> getStoreAccrued(
            @Parameter(description = "조회할 상점의 지갑 주소", example = "0xStoreWallet") 
            @PathVariable String address) {
        try {
            BigInteger balance = blockchainService.getStoreAccrued(address);
            return ResponseEntity.ok(new StoreAccruedResponse(address, balance.toString()));
        } catch (Exception e) {
            log.error("Store Accrued Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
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

    @Operation(summary = "지역 기부 취소", description = "대기(PENDING) 상태인 지역 기부를 취소하고 토큰을 환불합니다.")
    @PostMapping("/donate/region/cancel")
    public ResponseEntity<BlockchainTxResponse> cancelRegionDonation(@RequestBody CancelRegionDonationRequest req) {
        try {
            String txHash = blockchainService.cancelRegionDonation(req.getDonorAddress(), req.getDonationId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Cancel Region Donation Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역 기부 확정", description = "기부를 영구적으로 확정하고 지역 잔액에 포함시킵니다.")
    @PostMapping("/donate/region/confirm")
    public ResponseEntity<BlockchainTxResponse> confirmRegionDonation(@RequestBody ConfirmRegionDonationRequest req) {
        try {
            String txHash = blockchainService.confirmRegionDonation(req.getDonationId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Confirm Region Donation Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "사용(결제) 취소", description = "상점에 결제한 내역을 취소하고 수혜자에게 잔액을 환원합니다.")
    @PostMapping("/spend/cancel")
    public ResponseEntity<BlockchainTxResponse> cancelSpend(@RequestBody CancelSpendRequest req) {
        try {
            String txHash = blockchainService.cancelSpend(req.getCallerAddress(), req.getSpendId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Cancel Spend Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "지역 모금액 분배 (1/N)", description = "목표액이 달성된 경우 수혜자들에게 토큰을 분배합니다.")
    @PostMapping("/region/process")
    public ResponseEntity<BlockchainTxResponse> processRegion(@RequestBody ProcessRegionRequest req) {
        try {
            String txHash = blockchainService.processRegion(req.getRegionId(), req.getBeneficiaries(), new BigInteger(req.getExpiresAt()));
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Process Region Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "상점 정산 요청 등록", description = "상점이 플랫폼으로 누적 정산금액 지급을 요청합니다.")
    @PostMapping("/settlement/request")
    public ResponseEntity<BlockchainTxResponse> requestSettlement(@RequestBody RequestSettlementRequest req) {
        try {
            BlockchainManagerService.TxResult result = blockchainService.requestSettlement(req.getStoreAddress(), new BigInteger(req.getAmount()));
            return ResponseEntity.ok(BlockchainTxResponse.success(result.txHash, result.id));
        } catch (Exception e) {
            log.error("Request Settlement Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    @Operation(summary = "상점 정산 승인", description = "플랫폼이 상점의 정산 요청을 확인 후 승인 상태로 변경합니다.")
    @PostMapping("/settlement/approve")
    public ResponseEntity<BlockchainTxResponse> approveSettlement(@RequestBody ApproveSettlementRequest req) {
        try {
            String txHash = blockchainService.approveSettlement(req.getSettlementId());
            return ResponseEntity.ok(BlockchainTxResponse.success(txHash));
        } catch (Exception e) {
            log.error("Approve Settlement Error", e);
            return ResponseEntity.internalServerError().body(BlockchainTxResponse.fail(e.getMessage()));
        }
    }

    // ==========================================
    // 새로 추가된 기능들 (Read)
    // ==========================================

    @Operation(summary = "수혜자 토큰 할당량(사용 가능액) 조회", description = "특정 수혜자가 특정 지역 풀에서 사용할 수 있는 잔액을 조회합니다.")
    @GetMapping("/allocations/{regionId}/{beneficiaryAddress}")
    public ResponseEntity<AllocationResponse> getAllocationAvailable(
            @PathVariable long regionId,
            @PathVariable String beneficiaryAddress) {
        try {
            BigInteger amount = blockchainService.getAllocationAvailable(regionId, beneficiaryAddress);
            return ResponseEntity.ok(new AllocationResponse(beneficiaryAddress, regionId, amount.toString()));
        } catch (Exception e) {
            log.error("Get Allocation Error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(summary = "지역 모금액 현황 조회", description = "특정 지역 풀에 현재까지 모인 총 잔액(현재 + 이월)을 조회합니다.")
    @GetMapping("/regionPools/{regionId}")
    public ResponseEntity<RegionPoolResponse> getRegionPoolBalance(
            @PathVariable long regionId) {
        try {
            BigInteger amount = blockchainService.getRegionPoolBalance(regionId);
            return ResponseEntity.ok(new RegionPoolResponse(regionId, amount.toString()));
        } catch (Exception e) {
            log.error("Get Region Pool Balance Error", e);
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