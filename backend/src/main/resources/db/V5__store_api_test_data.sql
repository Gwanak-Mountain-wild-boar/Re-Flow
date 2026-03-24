-- ============================================================
-- Store API 검증용 Mock 데이터
-- ============================================================
-- [테스트 계정 정보]
--   수혜자(BENEFICIARY)
--     email    : beneficiary@test.com
--     password : password        (BCrypt 해시로 저장됨)
--     pin      : 123456          (BCrypt 해시로 저장됨)
--
--   가맹점(STORE)
--     email    : store@test.com
--     password : password        (BCrypt 해시로 저장됨)
--     pin      : 123456          (BCrypt 해시로 저장됨)
--
-- [검증 시나리오]
--   1. store@test.com 으로 로그인 → Access Token 획득
--   2. GET /store/history/payment  → PAYMENT 내역 2건 응답
--   3. GET /store/history/exchange → SETTLEMENT 내역 2건 응답
-- ============================================================

-- ============================================================
-- 1. accounts (지역 + 수혜자 + 가맹점)
-- ============================================================
INSERT INTO accounts (account_id, account_type, status,
                      encrypted_wallet_key, wallet_address,
                      created_at, updated_at)
OVERRIDING SYSTEM VALUE
VALUES
    -- 지역 계정 (region_id = 1)
    (1, 'REGION', 'ACTIVATED',
     'enc_region_wallet_key_01',
     '0xREGION000000000000000000000000000001',
     '2026-01-01 00:00:00', '2026-01-01 00:00:00'),

    -- 수혜자 계정 (user_id = 2)
    (2, 'USER', 'ACTIVATED',
     'enc_beneficiary_wallet_key_02',
     '0xBENEFICIARY000000000000000000000002',
     '2026-01-10 09:00:00', '2026-01-10 09:00:00'),

    -- 가맹점 계정 (user_id = 3)
    (3, 'USER', 'ACTIVATED',
     'enc_store_wallet_key_03',
     '0xSTORE0000000000000000000000000000003',
     '2026-01-10 10:00:00', '2026-01-10 10:00:00');


-- ============================================================
-- 2. regions
-- ============================================================
INSERT INTO regions (region_id, sido, sigungu, beneficiary_count)
VALUES (1, '서울특별시', '강남구', 1);


-- ============================================================
-- 3. store_categories
-- ============================================================
INSERT INTO store_categories (category_code, category_name)
VALUES ('FOOD01', '음식점');


-- ============================================================
-- 4. users
-- password_hash : BCrypt("password")
-- pin_code_hash : BCrypt("123456")
-- ============================================================
INSERT INTO users (user_id, category_code, role_type, name,
                   email, password_hash, pin_code_hash,
                   region_id, latitude, longitude, bank_account)
OVERRIDING SYSTEM VALUE
VALUES
    -- 수혜자
    (2, NULL, 'BENEFICIARY', '김수혜',
     'beneficiary@test.com',
     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
     '$2a$10$YwB5NJUEmBxP8HOyDrY8DeKzqUf9pLp8OaY0.0hbYJMiFpGOt7mJe',
     1, 37.51740, 127.04730, NULL),

    -- 가맹점
    (3, 'FOOD01', 'STORE', '테스트가게',
     'store@test.com',
     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
     '$2a$10$YwB5NJUEmBxP8HOyDrY8DeKzqUf9pLp8OaY0.0hbYJMiFpGOt7mJe',
     1, 37.51750, 127.04750, '110-123-456789');


-- ============================================================
-- 5. transactions
--
-- [결제 내역] GET /store/history/payment
--   → receiver_id = 3(가맹점), transaction_type = PAYMENT
--   응답의 userId = sender_id(수혜자)
--
-- [환급 내역] GET /store/history/exchange
--   → sender_id  = 3(가맹점), transaction_type = SETTLEMENT
-- ============================================================
INSERT INTO transactions (transaction_id, sender_id, receiver_id,
                          transaction_type, token_amount, period,
                          onchain_tx_hash, idempotency_key, created_at)
OVERRIDING SYSTEM VALUE
VALUES
    -- PAYMENT #1 : 수혜자 → 가맹점
    (101, 2, 3,
     'PAYMENT', 10000.000, '202601',
     '0xPAYMENTHASH0000000000000000000000000001',
     'idem-pay-101-test', '2026-01-18 10:11:12'),

    -- PAYMENT #2 : 수혜자 → 가맹점
    (102, 2, 3,
     'PAYMENT', 15000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000002',
     'idem-pay-102-test', '2026-03-05 10:11:12'),

    -- PAYMENT #3
    (103, 2, 3,
     'PAYMENT', 7000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000003',
     'idem-pay-103-test', '2026-03-08 09:12:00'),

    -- PAYMENT #4
    (104, 2, 3,
     'PAYMENT', 11000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000004',
     'idem-pay-104-test', '2026-03-09 18:21:22'),

    -- PAYMENT #5
    (105, 2, 3,
     'PAYMENT', 5000.000, '202602',
     '0xPAYMENTHASH0000000000000000000000000005',
     'idem-pay-105-test', '2026-02-01 13:40:10'),

    -- PAYMENT #6
    (106, 2, 3,
     'PAYMENT', 22000.000, '202602',
     '0xPAYMENTHASH0000000000000000000000000006',
     'idem-pay-106-test', '2026-02-14 11:10:33'),

    -- PAYMENT #7
    (107, 2, 3,
     'PAYMENT', 18000.000, '202602',
     '0xPAYMENTHASH0000000000000000000000000007',
     'idem-pay-107-test', '2026-02-20 20:00:01'),

    -- PAYMENT #8
    (108, 2, 3,
     'PAYMENT', 9000.000, '202601',
     '0xPAYMENTHASH0000000000000000000000000008',
     'idem-pay-108-test', '2026-01-21 08:08:08'),

    -- PAYMENT #9
    (109, 2, 3,
     'PAYMENT', 3000.000, '202601',
     '0xPAYMENTHASH0000000000000000000000000009',
     'idem-pay-109-test', '2026-01-25 15:45:19'),

    -- PAYMENT #10
    (110, 2, 3,
     'PAYMENT', 26000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000010',
     'idem-pay-110-test', '2026-03-11 12:00:00'),

    -- PAYMENT #11
    (111, 2, 3,
     'PAYMENT', 12000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000011',
     'idem-pay-111-test', '2026-03-12 12:00:00'),

    -- PAYMENT #12
    (112, 2, 3,
     'PAYMENT', 14000.000, '202603',
     '0xPAYMENTHASH0000000000000000000000000012',
     'idem-pay-112-test', '2026-03-13 12:00:00'),

    -- SETTLEMENT #1 : 가맹점이 정산(환급) 요청
    (201, 3, NULL,
     'SETTLEMENT', 25000.000, '202603',
     '0xSETTLEMENTHASH000000000000000000000001',
     'idem-settle-201-test', '2026-03-01 10:11:12'),

    -- SETTLEMENT #2 : 가맹점이 정산(환급) 요청
    (202, 3, NULL,
     'SETTLEMENT', 30000.000, '202602',
     '0xSETTLEMENTHASH000000000000000000000002',
     'idem-settle-202-test', '2026-02-05 10:11:12'),

    -- SETTLEMENT #3
    (203, 3, NULL,
     'SETTLEMENT', 27000.000, '202603',
     '0xSETTLEMENTHASH000000000000000000000003',
     'idem-settle-203-test', '2026-03-10 10:30:00'),

    -- SETTLEMENT #4
    (204, 3, NULL,
     'SETTLEMENT', 19000.000, '202601',
     '0xSETTLEMENTHASH000000000000000000000004',
     'idem-settle-204-test', '2026-01-31 10:30:00'),

    -- SETTLEMENT #5
    (205, 3, NULL,
     'SETTLEMENT', 45000.000, '202603',
     '0xSETTLEMENTHASH000000000000000000000005',
     'idem-settle-205-test', '2026-03-15 10:30:00'),

    -- SETTLEMENT #6
    (206, 3, NULL,
     'SETTLEMENT', 22000.000, '202602',
     '0xSETTLEMENTHASH000000000000000000000006',
     'idem-settle-206-test', '2026-02-18 10:30:00'),

    -- SETTLEMENT #7
    (207, 3, NULL,
     'SETTLEMENT', 31000.000, '202603',
     '0xSETTLEMENTHASH000000000000000000000007',
     'idem-settle-207-test', '2026-03-20 10:30:00'),

    -- SETTLEMENT #8
    (208, 3, NULL,
     'SETTLEMENT', 28000.000, '202602',
     '0xSETTLEMENTHASH000000000000000000000008',
     'idem-settle-208-test', '2026-02-25 10:30:00');


-- ============================================================
-- 6. IDENTITY 시퀀스 동기화
--    (GENERATED BY DEFAULT AS IDENTITY 사용 시 수동 INSERT
--     이후 자동 채번이 충돌하지 않도록 시퀀스를 최댓값 이후로 조정)
-- ============================================================
SELECT setval(
    pg_get_serial_sequence('transactions', 'transaction_id'),
    (SELECT MAX(transaction_id) FROM transactions)
);
