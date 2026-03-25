-- ============================================================
-- FDS 탐지 조건 검증용 Mock 데이터
-- ============================================================
-- [테스트 계정 정보] password: password / pin: 123456 (BCrypt)
--
-- [검증 시나리오]
--   POST /fds/batch/analyze?period=202603 실행 후 fds_log 확인
--
-- [시나리오별 탐지 조건]
--   user 60001 → STORE_CONCENTRATION  (동일 가맹점 집중 + 소진율 90%)
--   user 60002 → FAST_DRAIN           (지급 2일 내 24h 4건 + 소진율 90%)
--   user 60003 → COLLUSION            (고액 단건 150,000 + 소진율 75%)
--   user 60004 → ABNORMAL_FREQUENCY   (1시간 내 6건 연속)
--   user 60005 → NORMAL               (다중 가맹점 + 소진율 44%)
--
-- [주의사항]
--   FAST_DRAIN      : SQL 실행 후 24시간 이내 배치 실행 필요
--   ABNORMAL_FREQ   : SQL 실행 후 1시간 이내 배치 실행 필요
-- ============================================================


-- ============================================================
-- 0. FDS 전용 공통 데이터 (지역 계정, 가맹점 계정)
-- ============================================================
INSERT INTO accounts (account_id, account_type, status,
                      encrypted_wallet_key, wallet_address,
                      created_at, updated_at)
OVERRIDING SYSTEM VALUE
VALUES
    -- FDS 테스트용 지역 계정
    (60000, 'REGION', 'ACTIVATED',
     'enc_fds_region_key_60000',
     '0xFDS0REGION0000000000000000000060000',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    -- FDS 테스트용 가맹점 계정
    (60007, 'USER', 'ACTIVATED',
     'enc_fds_store_key_60007',
     '0xFDS0STORE000000000000000000000060007',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00')

ON CONFLICT (account_id) DO NOTHING;

INSERT INTO regions (region_id, sido, sigungu, beneficiary_count)
VALUES (60000, '서울특별시', '강남구', 0)
ON CONFLICT (region_id) DO NOTHING;

INSERT INTO store_categories (category_code, category_name)
VALUES ('FOOD01', '음식점')
ON CONFLICT (category_code) DO NOTHING;

INSERT INTO users (user_id, category_code, role_type, name,
                   email, password_hash, pin_code_hash,
                   region_id, bank_account)
OVERRIDING SYSTEM VALUE
VALUES
    (60007, 'FOOD01', 'STORE', 'FDS테스트가맹점',
     'fds_store@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, '110-000-000001')

ON CONFLICT (user_id) DO NOTHING;


-- ============================================================
-- 1. accounts
-- ============================================================
INSERT INTO accounts (account_id, account_type, status,
                      encrypted_wallet_key, wallet_address,
                      created_at, updated_at)
OVERRIDING SYSTEM VALUE
VALUES
    (60001, 'USER', 'ACTIVATED',
     'enc_fds_store_conc_key_60001',
     '0xFDS0STORECONC000000000000000060001',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    (60002, 'USER', 'ACTIVATED',
     'enc_fds_fast_drain_key_60002',
     '0xFDS0FASTDRAIN000000000000000060002',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    (60003, 'USER', 'ACTIVATED',
     'enc_fds_collusion_key_60003',
     '0xFDS0COLLUSION0000000000000000060003',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    (60004, 'USER', 'ACTIVATED',
     'enc_fds_abnorm_key_60004',
     '0xFDS0ABNORMFREQ00000000000000060004',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    (60005, 'USER', 'ACTIVATED',
     'enc_fds_normal_key_60005',
     '0xFDS0NORMAL0000000000000000000060005',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00'),

    (60006, 'USER', 'ACTIVATED',
     'enc_fds_store2_key_60006',
     '0xFDS0STORE200000000000000000000060006',
     '2025-06-01 00:00:00', '2025-06-01 00:00:00')

ON CONFLICT (account_id) DO NOTHING;


-- ============================================================
-- 2. users
-- ============================================================
INSERT INTO users (user_id, category_code, role_type, name,
                   email, password_hash, pin_code_hash,
                   region_id, bank_account)
OVERRIDING SYSTEM VALUE
VALUES
    -- STORE_CONCENTRATION 시나리오 수혜자
    (60001, NULL, 'BENEFICIARY', 'FDS테스트수혜자1',
     'fds_store_conc@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, NULL),

    -- FAST_DRAIN 시나리오 수혜자
    (60002, NULL, 'BENEFICIARY', 'FDS테스트수혜자2',
     'fds_fast_drain@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, NULL),

    -- COLLUSION 시나리오 수혜자
    (60003, NULL, 'BENEFICIARY', 'FDS테스트수혜자3',
     'fds_collusion@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, NULL),

    -- ABNORMAL_FREQUENCY 시나리오 수혜자
    (60004, NULL, 'BENEFICIARY', 'FDS테스트수혜자4',
     'fds_abnorm@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, NULL),

    -- NORMAL 시나리오 수혜자
    (60005, NULL, 'BENEFICIARY', 'FDS테스트수혜자5',
     'fds_normal@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, NULL),

    -- NORMAL 시나리오 두 번째 가맹점
    (60006, 'FOOD01', 'STORE', 'FDS테스트가게2',
     'fds_store2@test.com',
     '$2a$10$9pKgetIecdfacBV9dysbye9qMTTLb896jACZYBtUt94tYXamtYTCG',
     '$2a$10$vl1aX3xWIjaa/XxOFqjlnOk/.SlkFtyRn7gWOssgFmdCklHIME6Yy',
     60000, '110-999-888777')

ON CONFLICT (user_id) DO NOTHING;


-- ============================================================
-- 3. DISTRIBUTION transactions (period=202603)
--    월 지급액 설정 → monthly_allowance_used_ratio 계산 기준
-- ============================================================
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    -- 지역(60000) → user 60001 : 5일 전 지급 (STORE_CONCENTRATION용)
    (301, 60000, 60001,
     'DISTRIBUTION', 50000.000, '202603',
     NULL, 'idem-dist-301-fds', CURRENT_TIMESTAMP - INTERVAL '5 days'),

    -- 지역(60000) → user 60002 : 2일 전 지급 (FAST_DRAIN용, days_since_grant≈2)
    (302, 60000, 60002,
     'DISTRIBUTION', 50000.000, '202603',
     NULL, 'idem-dist-302-fds', CURRENT_TIMESTAMP - INTERVAL '2 days'),

    -- 지역(60000) → user 60003 : 2일 전 지급 (COLLUSION용, days_since_grant≈2)
    (303, 60000, 60003,
     'DISTRIBUTION', 200000.000, '202603',
     NULL, 'idem-dist-303-fds', CURRENT_TIMESTAMP - INTERVAL '2 days'),

    -- 지역(60000) → user 60004 : 2시간 전 지급 (ABNORMAL_FREQUENCY용)
    (304, 60000, 60004,
     'DISTRIBUTION', 50000.000, '202603',
     NULL, 'idem-dist-304-fds', CURRENT_TIMESTAMP - INTERVAL '2 hours'),

    -- 지역(60000) → user 60005 : 10일 전 지급 (NORMAL용)
    (305, 60000, 60005,
     'DISTRIBUTION', 50000.000, '202603',
     NULL, 'idem-dist-305-fds', CURRENT_TIMESTAMP - INTERVAL '10 days')

ON CONFLICT (transaction_id) DO NOTHING;


-- ============================================================
-- 4. PAYMENT transactions (period=202603)
-- ============================================================

-- ----------------------------------------------------------
-- Scenario 1: STORE_CONCENTRATION (user 60001 → store 60007)
--   조건: concentration=1.0 ≥ 0.8
--         used_ratio = 45,000/50,000 = 90% ≥ 70%
--   예상: REJECTED
-- ----------------------------------------------------------
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    (401, 60001, 60007, 'PAYMENT', 10000.000, '202602',
     NULL, 'idem-pay-401-fds', '2026-02-05 10:00:00'),
    (402, 60001, 60007, 'PAYMENT', 12000.000, '202602',
     NULL, 'idem-pay-402-fds', '2026-02-10 14:00:00'),
    (403, 60001, 60007, 'PAYMENT', 13000.000, '202602',
     NULL, 'idem-pay-403-fds', '2026-02-15 11:00:00'),
    (404, 60001, 60007, 'PAYMENT', 10000.000, '202602',
     NULL, 'idem-pay-404-fds', '2026-02-19 16:00:00')

ON CONFLICT (transaction_id) DO NOTHING;


-- ----------------------------------------------------------
-- Scenario 2: FAST_DRAIN (user 60002 → store 60007)
--   조건: used_ratio = 45,000/50,000 = 90% ≥ 80%
--         days_since_grant ≈ 2 ≤ 3
--         payments_last_24h = 4 ≥ 4
--   예상: REJECTED
-- ----------------------------------------------------------
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    (405, 60002, 60007, 'PAYMENT', 12000.000, '202602',
     NULL, 'idem-pay-405-fds', CURRENT_TIMESTAMP - INTERVAL '22 hours'),
    (406, 60002, 60007, 'PAYMENT', 12000.000, '202602',
     NULL, 'idem-pay-406-fds', CURRENT_TIMESTAMP - INTERVAL '20 hours'),
    (407, 60002, 60007, 'PAYMENT', 12000.000, '202602',
     NULL, 'idem-pay-407-fds', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
    (408, 60002, 60007, 'PAYMENT',  9000.000, '202602',
     NULL, 'idem-pay-408-fds', CURRENT_TIMESTAMP - INTERVAL '16 hours')

ON CONFLICT (transaction_id) DO NOTHING;


-- ----------------------------------------------------------
-- Scenario 3: COLLUSION (user 60003 → store 60007, 고액 단건)
--   조건: amount = 150,000 ≥ 100,000
--         concentration = 1.0 ≥ 0.9
--         used_ratio = 150,000/200,000 = 75% ≥ 70%
--         days_since_grant ≈ 2 ≤ 5
--   예상: REJECTED
-- ----------------------------------------------------------
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    (409, 60003, 60007, 'PAYMENT', 150000.000, '202602',
     NULL, 'idem-pay-409-fds', CURRENT_TIMESTAMP - INTERVAL '1 hour')

ON CONFLICT (transaction_id) DO NOTHING;


-- ----------------------------------------------------------
-- Scenario 4: ABNORMAL_FREQUENCY (user 60004 → store 60007)
--   조건: payments_last_24h = 6 ≥ 6
--         last_payment_hours_ago ≈ 0.17h ≤ 1h
--   예상: REJECTED
-- ----------------------------------------------------------
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    (410, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-410-fds', CURRENT_TIMESTAMP - INTERVAL '50 minutes'),
    (411, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-411-fds', CURRENT_TIMESTAMP - INTERVAL '42 minutes'),
    (412, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-412-fds', CURRENT_TIMESTAMP - INTERVAL '35 minutes'),
    (413, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-413-fds', CURRENT_TIMESTAMP - INTERVAL '27 minutes'),
    (414, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-414-fds', CURRENT_TIMESTAMP - INTERVAL '20 minutes'),
    (415, 60004, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-415-fds', CURRENT_TIMESTAMP - INTERVAL '10 minutes')

ON CONFLICT (transaction_id) DO NOTHING;


-- ----------------------------------------------------------
-- Scenario 5: NORMAL (user 60005, 다중 가맹점 정상 소비)
--   조건: concentration = 50% < 80%
--         used_ratio = 22,000/50,000 = 44% < 70%
--   예상: APPROVED
-- ----------------------------------------------------------
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    (416, 60005, 60007, 'PAYMENT', 5000.000, '202602',
     NULL, 'idem-pay-416-fds', '2026-02-05 10:00:00'),
    (417, 60005, 60006, 'PAYMENT', 6000.000, '202602',
     NULL, 'idem-pay-417-fds', '2026-02-10 14:00:00'),
    (418, 60005, 60007, 'PAYMENT', 4000.000, '202602',
     NULL, 'idem-pay-418-fds', '2026-02-15 11:00:00'),
    (419, 60005, 60006, 'PAYMENT', 7000.000, '202602',
     NULL, 'idem-pay-419-fds', '2026-02-19 16:00:00')

ON CONFLICT (transaction_id) DO NOTHING;


-- ============================================================
-- 5. IDENTITY 시퀀스 동기화
-- ============================================================
SELECT setval(
    pg_get_serial_sequence('transactions', 'transaction_id'),
    (SELECT MAX(transaction_id) FROM transactions)
);
