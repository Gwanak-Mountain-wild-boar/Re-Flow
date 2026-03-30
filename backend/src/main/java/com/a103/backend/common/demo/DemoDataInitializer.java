package com.a103.backend.common.demo;

import com.a103.backend.blockchain.dto.response.DonateTxResponse;
import com.a103.backend.blockchain.dto.response.MintTokenResponse;
import com.a103.backend.blockchain.dto.response.RequestSettlementResponse;
import com.a103.backend.blockchain.dto.response.SettlementTxResponse;
import com.a103.backend.blockchain.dto.response.SpendTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 시연(demo) 프로파일에서 앱 시작 시 자동으로 실행되는 mock 데이터 초기화 컴포넌트.
 *
 * <p>실행 조건: spring.profiles.active=...,demo
 * <p>특징:
 *   - 고정 ID 90001~90006 사용 → 재실행 시 cleanup 후 재초기화
 *   - JdbcTemplate 네이티브 SQL 사용 → JPA cascade/detach 문제 없음
 *   - 완전 초기화(6개 계정 모두 존재) 시 건너뜀
 */
@Slf4j
@Component
@Profile("demo")
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    // ─────────────────────────────────────────────────────────────────
    // 지역 ID
    // ─────────────────────────────────────────────────────────────────
    private static final int REGION1_ID = 11110;   // 서울특별시 종로구
    private static final int REGION2_ID = 11140;   // 서울특별시 중구

    // ─────────────────────────────────────────────────────────────────
    // 시연 계정 고정 ID 범위
    // ─────────────────────────────────────────────────────────────────
    // 기부자 90001 ~ 90005
    private static final int DONOR1_ID = 90001;
    private static final int DONOR2_ID = 90002;
    private static final int DONOR3_ID = 90003;
    private static final int DONOR4_ID = 90004;
    private static final int DONOR5_ID = 90005;

    // 수혜자 90011 ~ 90016 (지역1: BENE1-3, 지역2: BENE4-6)
    private static final int BENE1_ID  = 90011;
    private static final int BENE2_ID  = 90012;
    private static final int BENE3_ID  = 90013;
    private static final int BENE4_ID  = 90014;
    private static final int BENE5_ID  = 90015;
    private static final int BENE6_ID  = 90016;

    // 상점 90021 ~ 90025 (지역1: STORE1-3, 지역2: STORE4-5)
    private static final int STORE1_ID = 90021;
    private static final int STORE2_ID = 90022;
    private static final int STORE3_ID = 90023;
    private static final int STORE4_ID = 90024;
    private static final int STORE5_ID = 90025;

    // cleanup 범위 & 완전 초기화 판단 기준
    private static final int DEMO_ID_MIN          = DONOR1_ID; // 90001
    private static final int DEMO_ID_MAX          = STORE5_ID; // 90025
    private static final int TOTAL_DEMO_ACCOUNTS  = 16;  // 5donors + 6benes + 5stores

    private static final long   MIN_THRESHOLD = 1_000L;
    private static final String DEMO_PASSWORD = "password";
    private static final String DEMO_PIN      = "123456";

    private final BlockchainManagerService blockchainManagerService;
    private final PasswordEncoder          passwordEncoder;
    private final JdbcTemplate             jdbcTemplate;

    // ─────────────────────────────────────────────────────────────────
    @Override
    public void run(ApplicationArguments args) {
        Integer doneCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM accounts a " +
                "JOIN users u ON u.user_id = a.account_id " +
                "WHERE a.account_id BETWEEN ? AND ? " +
                "AND a.wallet_address NOT LIKE 'PLACEHOLDER%'",
                Integer.class, DEMO_ID_MIN, DEMO_ID_MAX);

        if (doneCount != null && doneCount == TOTAL_DEMO_ACCOUNTS) {
            log.info("[Demo] 시연 데이터가 이미 완전히 초기화되어 있습니다 — 건너뜁니다.");
            printLoginInfo();
            return;
        }

        log.info("[Demo] 기존 시연 데이터 정리 중... (감지된 계정: {}개)", doneCount);
        cleanupDemoData();

        try {
            initializeDemoData();
            log.info("[Demo] ===== 시연 데이터 초기화 완료 =====");
            printLoginInfo();
        } catch (Exception e) {
            log.error("[Demo] 시연 데이터 초기화 실패", e);
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // 기존 시연 데이터 정리 (FK 순서: transactions → users → accounts)
    // ─────────────────────────────────────────────────────────────────
    private void cleanupDemoData() {
        jdbcTemplate.update("DELETE FROM transactions WHERE idempotency_key LIKE 'idem-demo-%'");
        jdbcTemplate.update("DELETE FROM users    WHERE user_id    BETWEEN ? AND ?", DEMO_ID_MIN, DEMO_ID_MAX);
        jdbcTemplate.update("DELETE FROM accounts WHERE account_id BETWEEN ? AND ?", DEMO_ID_MIN, DEMO_ID_MAX);
        log.info("[Demo] 정리 완료");
    }

    private void initializeDemoData() throws Exception {
        String period = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        log.info("[Demo] 기간: {}", period);

        // ─────────────────────────────────────────────────────────────
        // Step 1. 블록체인 지갑 생성 (16개)
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 1: 지갑 생성 중...");
        String[] donor1W = blockchainManagerService.createCustodialWallet();
        String[] donor2W = blockchainManagerService.createCustodialWallet();
        String[] donor3W = blockchainManagerService.createCustodialWallet();
        String[] donor4W = blockchainManagerService.createCustodialWallet();
        String[] donor5W = blockchainManagerService.createCustodialWallet();
        String[] bene1W  = blockchainManagerService.createCustodialWallet();
        String[] bene2W  = blockchainManagerService.createCustodialWallet();
        String[] bene3W  = blockchainManagerService.createCustodialWallet();
        String[] bene4W  = blockchainManagerService.createCustodialWallet();
        String[] bene5W  = blockchainManagerService.createCustodialWallet();
        String[] bene6W  = blockchainManagerService.createCustodialWallet();
        String[] store1W = blockchainManagerService.createCustodialWallet();
        String[] store2W = blockchainManagerService.createCustodialWallet();
        String[] store3W = blockchainManagerService.createCustodialWallet();
        String[] store4W = blockchainManagerService.createCustodialWallet();
        String[] store5W = blockchainManagerService.createCustodialWallet();

        String donor1Addr = donor1W[0], donor1Key = donor1W[1];
        String donor2Addr = donor2W[0], donor2Key = donor2W[1];
        String donor3Addr = donor3W[0], donor3Key = donor3W[1];
        String donor4Addr = donor4W[0], donor4Key = donor4W[1];
        String donor5Addr = donor5W[0], donor5Key = donor5W[1];
        String bene1Addr  = bene1W[0],  bene1Key  = bene1W[1];
        String bene2Addr  = bene2W[0],  bene2Key  = bene2W[1];
        String bene3Addr  = bene3W[0],  bene3Key  = bene3W[1];
        String bene4Addr  = bene4W[0],  bene4Key  = bene4W[1];
        String bene5Addr  = bene5W[0],  bene5Key  = bene5W[1];
        String bene6Addr  = bene6W[0],  bene6Key  = bene6W[1];
        String store1Addr = store1W[0], store1Key = store1W[1];
        String store2Addr = store2W[0], store2Key = store2W[1];
        String store3Addr = store3W[0], store3Key = store3W[1];
        String store4Addr = store4W[0], store4Key = store4W[1];
        String store5Addr = store5W[0], store5Key = store5W[1];

        // ─────────────────────────────────────────────────────────────
        // Step 2. 지역 풀 초기화 (2개 지역)
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 2: 지역 풀 초기화 (region1={}, region2={})...", REGION1_ID, REGION2_ID);
        blockchainManagerService.setupRegionPool(REGION1_ID, BigInteger.valueOf(MIN_THRESHOLD));
        blockchainManagerService.setupRegionPool(REGION2_ID, BigInteger.valueOf(MIN_THRESHOLD));

        // ─────────────────────────────────────────────────────────────
        // Step 3. 역할 부여 (1=DONOR, 2=BENEFICIARY, 3=STORE)
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 3: 역할 부여 중...");
        blockchainManagerService.assignRole(donor1Addr, 1);
        blockchainManagerService.assignRole(donor2Addr, 1);
        blockchainManagerService.assignRole(donor3Addr, 1);
        blockchainManagerService.assignRole(donor4Addr, 1);
        blockchainManagerService.assignRole(donor5Addr, 1);
        blockchainManagerService.assignRole(bene1Addr,  2);
        blockchainManagerService.assignRole(bene2Addr,  2);
        blockchainManagerService.assignRole(bene3Addr,  2);
        blockchainManagerService.assignRole(bene4Addr,  2);
        blockchainManagerService.assignRole(bene5Addr,  2);
        blockchainManagerService.assignRole(bene6Addr,  2);
        blockchainManagerService.assignRole(store1Addr, 3);
        blockchainManagerService.assignRole(store2Addr, 3);
        blockchainManagerService.assignRole(store3Addr, 3);
        blockchainManagerService.assignRole(store4Addr, 3);
        blockchainManagerService.assignRole(store5Addr, 3);

        // ─────────────────────────────────────────────────────────────
        // Step 3b. 상점 카테고리 초기화
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 3b: 상점 카테고리 초기화...");
        jdbcTemplate.update("INSERT INTO store_categories (category_code, category_name) VALUES ('FOOD01', '음식점')   ON CONFLICT (category_code) DO NOTHING");
        jdbcTemplate.update("INSERT INTO store_categories (category_code, category_name) VALUES ('MART01', '마트')     ON CONFLICT (category_code) DO NOTHING");
        jdbcTemplate.update("INSERT INTO store_categories (category_code, category_name) VALUES ('PHAR01', '약국')     ON CONFLICT (category_code) DO NOTHING");
        jdbcTemplate.update("INSERT INTO store_categories (category_code, category_name) VALUES ('CONV01', '편의점')   ON CONFLICT (category_code) DO NOTHING");
        jdbcTemplate.update("INSERT INTO store_categories (category_code, category_name) VALUES ('CAFE01', '카페')     ON CONFLICT (category_code) DO NOTHING");

        // ─────────────────────────────────────────────────────────────
        // Step 3c. 지역 계정 + 지역 레코드 보장 (2개 지역)
        //   regions 테이블은 accounts(account_id) FK를 가지므로
        //   account(REGION) 먼저 INSERT 후 regions INSERT
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 3c: 지역 데이터 보장 중...");
        ensureRegion(REGION1_ID, "서울특별시", "종로구");
        ensureRegion(REGION2_ID, "서울특별시", "중구");

        // ─────────────────────────────────────────────────────────────
        // Step 4. Account + User DB 저장 (고정 ID, JdbcTemplate)
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 4: DB 계정 저장 중...");
        String pwHash  = passwordEncoder.encode(DEMO_PASSWORD);
        String pinHash = passwordEncoder.encode(DEMO_PIN);

        // accounts
        insertAccount(DONOR1_ID, donor1Addr, donor1Key);
        insertAccount(DONOR2_ID, donor2Addr, donor2Key);
        insertAccount(DONOR3_ID, donor3Addr, donor3Key);
        insertAccount(DONOR4_ID, donor4Addr, donor4Key);
        insertAccount(DONOR5_ID, donor5Addr, donor5Key);
        insertAccount(BENE1_ID,  bene1Addr,  bene1Key);
        insertAccount(BENE2_ID,  bene2Addr,  bene2Key);
        insertAccount(BENE3_ID,  bene3Addr,  bene3Key);
        insertAccount(BENE4_ID,  bene4Addr,  bene4Key);
        insertAccount(BENE5_ID,  bene5Addr,  bene5Key);
        insertAccount(BENE6_ID,  bene6Addr,  bene6Key);
        insertAccount(STORE1_ID, store1Addr, store1Key);
        insertAccount(STORE2_ID, store2Addr, store2Key);
        insertAccount(STORE3_ID, store3Addr, store3Key);
        insertAccount(STORE4_ID, store4Addr, store4Key);
        insertAccount(STORE5_ID, store5Addr, store5Key);

        // users — 기부자 (region 없음)
        insertUser(DONOR1_ID, "demo_donor1@test.com", "시연기부자1", "DONOR", null,     null,       "110-1001-000001", pwHash, pinHash);
        insertUser(DONOR2_ID, "demo_donor2@test.com", "시연기부자2", "DONOR", null,     null,       "110-1002-000002", pwHash, pinHash);
        insertUser(DONOR3_ID, "demo_donor3@test.com", "시연기부자3", "DONOR", null,     null,       "110-1003-000003", pwHash, pinHash);
        insertUser(DONOR4_ID, "demo_donor4@test.com", "시연기부자4", "DONOR", null,     null,       "110-1004-000004", pwHash, pinHash);
        insertUser(DONOR5_ID, "demo_donor5@test.com", "시연기부자5", "DONOR", null,     null,       "110-1005-000005", pwHash, pinHash);

        // users — 수혜자 (지역1: BENE1-3, 지역2: BENE4-6)
        insertUser(BENE1_ID,  "demo_bene1@test.com",  "시연수혜자1", "BENEFICIARY", null,     REGION1_ID, null,              pwHash, pinHash);
        insertUser(BENE2_ID,  "demo_bene2@test.com",  "시연수혜자2", "BENEFICIARY", null,     REGION1_ID, null,              pwHash, pinHash);
        insertUser(BENE3_ID,  "demo_bene3@test.com",  "시연수혜자3", "BENEFICIARY", null,     REGION1_ID, null,              pwHash, pinHash);
        insertUser(BENE4_ID,  "demo_bene4@test.com",  "시연수혜자4", "BENEFICIARY", null,     REGION2_ID, null,              pwHash, pinHash);
        insertUser(BENE5_ID,  "demo_bene5@test.com",  "시연수혜자5", "BENEFICIARY", null,     REGION2_ID, null,              pwHash, pinHash);
        insertUser(BENE6_ID,  "demo_bene6@test.com",  "시연수혜자6", "BENEFICIARY", null,     REGION2_ID, null,              pwHash, pinHash);

        // users — 상점 (지역1: STORE1-3, 지역2: STORE4-5)
        insertUser(STORE1_ID, "demo_store1@test.com", "시연음식점",  "STORE", "FOOD01", REGION1_ID, "110-2001-000001", pwHash, pinHash);
        insertUser(STORE2_ID, "demo_store2@test.com", "시연마트",    "STORE", "MART01", REGION1_ID, "110-2002-000002", pwHash, pinHash);
        insertUser(STORE3_ID, "demo_store3@test.com", "시연약국",    "STORE", "PHAR01", REGION1_ID, "110-2003-000003", pwHash, pinHash);
        insertUser(STORE4_ID, "demo_store4@test.com", "시연편의점",  "STORE", "CONV01", REGION2_ID, "110-2004-000004", pwHash, pinHash);
        insertUser(STORE5_ID, "demo_store5@test.com", "시연카페",    "STORE", "CAFE01", REGION2_ID, "110-2005-000005", pwHash, pinHash);

        jdbcTemplate.update("UPDATE regions SET beneficiary_count = 3 WHERE region_id = ?", REGION1_ID);
        jdbcTemplate.update("UPDATE regions SET beneficiary_count = 3 WHERE region_id = ?", REGION2_ID);

        // ─────────────────────────────────────────────────────────────
        // Step 5. 토큰 민팅
        //   기부자1: 12,000토큰  기부자2: 8,000토큰  기부자3: 5,000토큰
        //   기부자4: 8,000토큰  기부자5: 5,000토큰
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 5: 토큰 민팅 중...");
        MintTokenResponse mint1 = blockchainManagerService.buyDonationToken(donor1Addr, BigInteger.valueOf(12_000_000));
        MintTokenResponse mint2 = blockchainManagerService.buyDonationToken(donor2Addr, BigInteger.valueOf( 8_000_000));
        MintTokenResponse mint3 = blockchainManagerService.buyDonationToken(donor3Addr, BigInteger.valueOf( 5_000_000));
        MintTokenResponse mint4 = blockchainManagerService.buyDonationToken(donor4Addr, BigInteger.valueOf( 8_000_000));
        MintTokenResponse mint5 = blockchainManagerService.buyDonationToken(donor5Addr, BigInteger.valueOf( 5_000_000));

        insertTx(null, DONOR1_ID, "CHARGE", "12000.000", period, mint1.getTransactionHash(), "idem-demo-charge-" + DONOR1_ID);
        insertTx(null, DONOR2_ID, "CHARGE",  "8000.000", period, mint2.getTransactionHash(), "idem-demo-charge-" + DONOR2_ID);
        insertTx(null, DONOR3_ID, "CHARGE",  "5000.000", period, mint3.getTransactionHash(), "idem-demo-charge-" + DONOR3_ID);
        insertTx(null, DONOR4_ID, "CHARGE",  "8000.000", period, mint4.getTransactionHash(), "idem-demo-charge-" + DONOR4_ID);
        insertTx(null, DONOR5_ID, "CHARGE",  "5000.000", period, mint5.getTransactionHash(), "idem-demo-charge-" + DONOR5_ID);

        // ─────────────────────────────────────────────────────────────
        // Step 6. 지역 기부
        //   지역1: donor1(9,000,000) + donor2(6,000,000) + donor3(3,000,000) = 18,000,000
        //   지역2: donor4(6,000,000) + donor5(3,000,000) =  9,000,000
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 6: 지역 기부 중...");
        DonateTxResponse donate1 = blockchainManagerService.donateToRegion(donor1Addr, REGION1_ID, BigInteger.valueOf(9_000_000));
        DonateTxResponse donate2 = blockchainManagerService.donateToRegion(donor2Addr, REGION1_ID, BigInteger.valueOf(6_000_000));
        DonateTxResponse donate3 = blockchainManagerService.donateToRegion(donor3Addr, REGION1_ID, BigInteger.valueOf(3_000_000));
        DonateTxResponse donate4 = blockchainManagerService.donateToRegion(donor4Addr, REGION2_ID, BigInteger.valueOf(6_000_000));
        DonateTxResponse donate5 = blockchainManagerService.donateToRegion(donor5Addr, REGION2_ID, BigInteger.valueOf(3_000_000));

        long donId1 = donate1.getEvents().getDonatedToRegion().getDonationId();
        long donId2 = donate2.getEvents().getDonatedToRegion().getDonationId();
        long donId3 = donate3.getEvents().getDonatedToRegion().getDonationId();
        long donId4 = donate4.getEvents().getDonatedToRegion().getDonationId();
        long donId5 = donate5.getEvents().getDonatedToRegion().getDonationId();

        insertTx(DONOR1_ID, REGION1_ID, "DONATION", "9000.000", period, donate1.getTransactionHash(), "idem-demo-donate-" + DONOR1_ID);
        insertTx(DONOR2_ID, REGION1_ID, "DONATION", "6000.000", period, donate2.getTransactionHash(), "idem-demo-donate-" + DONOR2_ID);
        insertTx(DONOR3_ID, REGION1_ID, "DONATION", "3000.000", period, donate3.getTransactionHash(), "idem-demo-donate-" + DONOR3_ID);
        insertTx(DONOR4_ID, REGION2_ID, "DONATION", "6000.000", period, donate4.getTransactionHash(), "idem-demo-donate-" + DONOR4_ID);
        insertTx(DONOR5_ID, REGION2_ID, "DONATION", "3000.000", period, donate5.getTransactionHash(), "idem-demo-donate-" + DONOR5_ID);

        // ─────────────────────────────────────────────────────────────
        // Step 7. 기부 일괄 확정
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 7: 기부 확정 중...");
        blockchainManagerService.confirmRegionDonation(donId1);
        blockchainManagerService.confirmRegionDonation(donId2);
        blockchainManagerService.confirmRegionDonation(donId3);
        blockchainManagerService.confirmRegionDonation(donId4);
        blockchainManagerService.confirmRegionDonation(donId5);

        // blockchainManagerService.confirmRegionDonationBatch(List.of(donId1, donId2, donId3));
        // blockchainManagerService.confirmRegionDonationBatch(List.of(donId4, donId5));

        // ─────────────────────────────────────────────────────────────
        // Step 8. 수집 → 청크 분배 → 최종화
        //   지역1: 18,000,000 → 3명 → 각 6,000,000
        //   지역2:  9,000,000 → 3명 → 각 3,000,000
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 8: 지역 분배 중...");
        blockchainManagerService.collectRegionFunds(REGION1_ID);
        var dist1 = blockchainManagerService.distributeChunk(
                REGION1_ID, List.of(bene1Addr, bene2Addr, bene3Addr), BigInteger.valueOf(6_000_000));
        blockchainManagerService.finalizeDistribution(REGION1_ID);

        blockchainManagerService.collectRegionFunds(REGION2_ID);
        var dist2 = blockchainManagerService.distributeChunk(
                REGION2_ID, List.of(bene4Addr, bene5Addr, bene6Addr), BigInteger.valueOf(3_000_000));
        blockchainManagerService.finalizeDistribution(REGION2_ID);

        String distHash1 = dist1.getTxHash();
        String distHash2 = dist2.getTxHash();

        insertTx(REGION1_ID, BENE1_ID, "DISTRIBUTION", "6000.000", period, distHash1, "idem-demo-dist-" + BENE1_ID);
        insertTx(REGION1_ID, BENE2_ID, "DISTRIBUTION", "6000.000", period, distHash1, "idem-demo-dist-" + BENE2_ID);
        insertTx(REGION1_ID, BENE3_ID, "DISTRIBUTION", "6000.000", period, distHash1, "idem-demo-dist-" + BENE3_ID);
        insertTx(REGION2_ID, BENE4_ID, "DISTRIBUTION", "3000.000", period, distHash2, "idem-demo-dist-" + BENE4_ID);
        insertTx(REGION2_ID, BENE5_ID, "DISTRIBUTION", "3000.000", period, distHash2, "idem-demo-dist-" + BENE5_ID);
        insertTx(REGION2_ID, BENE6_ID, "DISTRIBUTION", "3000.000", period, distHash2, "idem-demo-dist-" + BENE6_ID);

        // ─────────────────────────────────────────────────────────────
        // Step 9. 수혜자 결제 (authorizeSpend)
        //   지역1 수혜자 (각 6,000토큰 보유):
        //     BENE1 → STORE1: 2,000 / BENE1 → STORE2: 1,500
        //     BENE2 → STORE1: 2,500 / BENE2 → STORE3:   800
        //     BENE3 → STORE2: 1,200 / BENE3 → STORE3:   600
        //   지역2 수혜자 (각 3,000토큰 보유):
        //     BENE4 → STORE4: 1,500 / BENE4 → STORE5:   700
        //     BENE5 → STORE4: 1,200 / BENE5 → STORE5:   500
        //     BENE6 → STORE4:   900 / BENE6 → STORE5:   300
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 9: 수혜자 결제 중...");
        SpendTxResponse pay1  = blockchainManagerService.authorizeSpend(bene1Addr, REGION1_ID, store1Addr, BigInteger.valueOf(2_000_000));
        SpendTxResponse pay2  = blockchainManagerService.authorizeSpend(bene1Addr, REGION1_ID, store2Addr, BigInteger.valueOf(1_500_000));
        SpendTxResponse pay3  = blockchainManagerService.authorizeSpend(bene2Addr, REGION1_ID, store1Addr, BigInteger.valueOf(2_500_000));
        SpendTxResponse pay4  = blockchainManagerService.authorizeSpend(bene2Addr, REGION1_ID, store3Addr, BigInteger.valueOf(  800_000));
        SpendTxResponse pay5  = blockchainManagerService.authorizeSpend(bene3Addr, REGION1_ID, store2Addr, BigInteger.valueOf(1_200_000));
        SpendTxResponse pay6  = blockchainManagerService.authorizeSpend(bene3Addr, REGION1_ID, store3Addr, BigInteger.valueOf(  600_000));
        SpendTxResponse pay7  = blockchainManagerService.authorizeSpend(bene4Addr, REGION2_ID, store4Addr, BigInteger.valueOf(1_500_000));
        SpendTxResponse pay8  = blockchainManagerService.authorizeSpend(bene4Addr, REGION2_ID, store5Addr, BigInteger.valueOf(  700_000));
        SpendTxResponse pay9  = blockchainManagerService.authorizeSpend(bene5Addr, REGION2_ID, store4Addr, BigInteger.valueOf(1_200_000));
        SpendTxResponse pay10 = blockchainManagerService.authorizeSpend(bene5Addr, REGION2_ID, store5Addr, BigInteger.valueOf(  500_000));
        SpendTxResponse pay11 = blockchainManagerService.authorizeSpend(bene6Addr, REGION2_ID, store4Addr, BigInteger.valueOf(  900_000));
        SpendTxResponse pay12 = blockchainManagerService.authorizeSpend(bene6Addr, REGION2_ID, store5Addr, BigInteger.valueOf(  300_000));

        insertTx(BENE1_ID, STORE1_ID, "PAYMENT", "2000.000", period, pay1.getTransactionHash(),  "idem-demo-pay-" + BENE1_ID + "-" + STORE1_ID);
        insertTx(BENE1_ID, STORE2_ID, "PAYMENT", "1500.000", period, pay2.getTransactionHash(),  "idem-demo-pay-" + BENE1_ID + "-" + STORE2_ID);
        insertTx(BENE2_ID, STORE1_ID, "PAYMENT", "2500.000", period, pay3.getTransactionHash(),  "idem-demo-pay-" + BENE2_ID + "-" + STORE1_ID);
        insertTx(BENE2_ID, STORE3_ID, "PAYMENT",  "800.000", period, pay4.getTransactionHash(),  "idem-demo-pay-" + BENE2_ID + "-" + STORE3_ID);
        insertTx(BENE3_ID, STORE2_ID, "PAYMENT", "1200.000", period, pay5.getTransactionHash(),  "idem-demo-pay-" + BENE3_ID + "-" + STORE2_ID);
        insertTx(BENE3_ID, STORE3_ID, "PAYMENT",  "600.000", period, pay6.getTransactionHash(),  "idem-demo-pay-" + BENE3_ID + "-" + STORE3_ID);
        insertTx(BENE4_ID, STORE4_ID, "PAYMENT", "1500.000", period, pay7.getTransactionHash(),  "idem-demo-pay-" + BENE4_ID + "-" + STORE4_ID);
        insertTx(BENE4_ID, STORE5_ID, "PAYMENT",  "700.000", period, pay8.getTransactionHash(),  "idem-demo-pay-" + BENE4_ID + "-" + STORE5_ID);
        insertTx(BENE5_ID, STORE4_ID, "PAYMENT", "1200.000", period, pay9.getTransactionHash(),  "idem-demo-pay-" + BENE5_ID + "-" + STORE4_ID);
        insertTx(BENE5_ID, STORE5_ID, "PAYMENT",  "500.000", period, pay10.getTransactionHash(), "idem-demo-pay-" + BENE5_ID + "-" + STORE5_ID);
        insertTx(BENE6_ID, STORE4_ID, "PAYMENT",  "900.000", period, pay11.getTransactionHash(), "idem-demo-pay-" + BENE6_ID + "-" + STORE4_ID);
        insertTx(BENE6_ID, STORE5_ID, "PAYMENT",  "300.000", period, pay12.getTransactionHash(), "idem-demo-pay-" + BENE6_ID + "-" + STORE5_ID);

        // ─────────────────────────────────────────────────────────────
        // Step 10. 상점 정산 (request → approve → pay)
        //   STORE1: 4,500토큰 (2,000 + 2,500)
        //   STORE2: 2,700토큰 (1,500 + 1,200)
        //   STORE3: 1,400토큰 (800 + 600)
        //   STORE4: 3,600토큰 (1,500 + 1,200 + 900)
        //   STORE5: 1,500토큰 (700 + 500 + 300)
        // ─────────────────────────────────────────────────────────────
        log.info("[Demo] Step 10: 상점 정산 처리 중...");
        SettlementTxResponse settle1 = settleStore(store1Addr, BigInteger.valueOf(4_500_000));
        SettlementTxResponse settle2 = settleStore(store2Addr, BigInteger.valueOf(2_700_000));
        SettlementTxResponse settle3 = settleStore(store3Addr, BigInteger.valueOf(1_400_000));
        SettlementTxResponse settle4 = settleStore(store4Addr, BigInteger.valueOf(3_600_000));
        SettlementTxResponse settle5 = settleStore(store5Addr, BigInteger.valueOf(1_500_000));

        insertTx(STORE1_ID, null, "SETTLEMENT", "4500.000", period, settle1.getTransactionHash(), "idem-demo-settle-" + STORE1_ID);
        insertTx(STORE2_ID, null, "SETTLEMENT", "2700.000", period, settle2.getTransactionHash(), "idem-demo-settle-" + STORE2_ID);
        insertTx(STORE3_ID, null, "SETTLEMENT", "1400.000", period, settle3.getTransactionHash(), "idem-demo-settle-" + STORE3_ID);
        insertTx(STORE4_ID, null, "SETTLEMENT", "3600.000", period, settle4.getTransactionHash(), "idem-demo-settle-" + STORE4_ID);
        insertTx(STORE5_ID, null, "SETTLEMENT", "1500.000", period, settle5.getTransactionHash(), "idem-demo-settle-" + STORE5_ID);
    }

    // ─────────────────────────────────────────────────────────────────
    // 헬퍼: 지역 계정 + 지역 레코드 보장
    // ─────────────────────────────────────────────────────────────────
    private void ensureRegion(int regionId, String sido, String sigungu) {
        jdbcTemplate.update(
                "INSERT INTO accounts " +
                "(account_id, account_type, status, encrypted_wallet_key, wallet_address, created_at, updated_at) " +
                "OVERRIDING SYSTEM VALUE " +
                "VALUES (?, 'REGION'::account_type, 'ACTIVATED'::account_status, ?, ?, NOW(), NOW()) " +
                "ON CONFLICT (account_id) DO NOTHING",
                regionId,
                "REGION_KEY_" + regionId,
                "REGION_ADDR_" + regionId);
        jdbcTemplate.update(
                "INSERT INTO regions (region_id, sido, sigungu, beneficiary_count) " +
                "VALUES (?, ?, ?, 0) ON CONFLICT (region_id) DO NOTHING",
                regionId, sido, sigungu);
    }

    // ─────────────────────────────────────────────────────────────────
    // 헬퍼: 정산 (request → approve → pay)
    // ─────────────────────────────────────────────────────────────────
    private SettlementTxResponse settleStore(String storeAddr, BigInteger amount) throws Exception {
        RequestSettlementResponse req = blockchainManagerService.requestSettlement(storeAddr, amount);
        blockchainManagerService.approveSettlement(req.getSettlementId());
        return blockchainManagerService.paySettlement(req.getSettlementId());
    }

    // ─────────────────────────────────────────────────────────────────
    // 헬퍼: accounts INSERT
    // ─────────────────────────────────────────────────────────────────
    private void insertAccount(int id, String walletAddress, String encryptedKey) {
        jdbcTemplate.update(
                "INSERT INTO accounts " +
                "(account_id, account_type, status, encrypted_wallet_key, wallet_address, created_at, updated_at) " +
                "OVERRIDING SYSTEM VALUE " +
                "VALUES (?, 'USER'::account_type, 'ACTIVATED'::account_status, ?, ?, NOW(), NOW())",
                id, encryptedKey, walletAddress);
    }

    // ─────────────────────────────────────────────────────────────────
    // 헬퍼: users INSERT
    // ─────────────────────────────────────────────────────────────────
    private void insertUser(int id, String email, String name, String roleType,
                             String categoryCode, Integer regionId, String bankAccount,
                             String pwHash, String pinHash) {
        jdbcTemplate.update(
                "INSERT INTO users " +
                "(user_id, email, name, role_type, category_code, region_id, bank_account, password_hash, pin_code_hash) " +
                "OVERRIDING SYSTEM VALUE " +
                "VALUES (?, ?, ?, ?::user_role_type, ?, ?, ?, ?, ?)",
                id, email, name, roleType, categoryCode, regionId, bankAccount, pwHash, pinHash);
    }

    // ─────────────────────────────────────────────────────────────────
    // 헬퍼: transactions INSERT
    // ─────────────────────────────────────────────────────────────────
    private void insertTx(Integer senderId, Integer receiverId, String type,
                           String amount, String period, String txHash, String idemKey) {
        jdbcTemplate.update(
                "INSERT INTO transactions " +
                "(sender_id, receiver_id, transaction_type, token_amount, period, onchain_tx_hash, idempotency_key) " +
                "VALUES (?, ?, ?::transaction_type, ?, ?, ?, ?)",
                senderId, receiverId, type, new BigDecimal(amount), period, txHash, idemKey);
    }

    private void printLoginInfo() {
        log.info("[Demo] ===== 시연 계정 정보 =====");
        log.info("[Demo] [기부자 5명]  demo_donor1~5@test.com  / demo1234");
        log.info("[Demo] [수혜자 - 지역1 종로구]  demo_bene1~3@test.com   / demo1234  (PIN: 123456)");
        log.info("[Demo] [수혜자 - 지역2 중구  ]  demo_bene4~6@test.com   / demo1234  (PIN: 123456)");
        log.info("[Demo] [상점   - 지역1 종로구]  demo_store1~3@test.com  / demo1234  (음식점/마트/약국)");
        log.info("[Demo] [상점   - 지역2 중구  ]  demo_store4~5@test.com  / demo1234  (편의점/카페)");
        log.info("[Demo] ==========================");
    }
}
