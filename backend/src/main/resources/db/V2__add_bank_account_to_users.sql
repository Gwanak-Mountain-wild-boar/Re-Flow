-- =========================
-- 1. ENUM TYPE 생성
-- =========================
CREATE TYPE fds_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED');

CREATE TYPE transaction_type AS ENUM (
    'ISSUANCE',
    'EXCHANGE',
    'DONATION',
    'DONATION_CANCELLATION',
    'PAYMENT',
    'DISTRIBUTION',
    'CARRYOVER',
    'EXPIRATION',
    'SETTLEMENT'
);

CREATE TYPE user_role_type AS ENUM ('DONOR', 'BENEFICIARY', 'STORE');

CREATE TYPE account_type AS ENUM ('USER', 'REGION');

CREATE TYPE account_status AS ENUM ('ACTIVATED', 'DELETED');


-- =========================
-- 2. accounts
-- =========================
CREATE TABLE accounts (
                          account_id           INT PRIMARY KEY,
                          account_type         account_type NOT NULL,
                          status               account_status NOT NULL,
                          encrypted_wallet_key VARCHAR(100) NOT NULL,
                          wallet_address       VARCHAR(100) NOT NULL UNIQUE,
                          created_at           TIMESTAMP NOT NULL,
                          updated_at           TIMESTAMP NOT NULL,
                          deleted_at           TIMESTAMP NULL
);


-- =========================
-- 3. regions
--    원문 구조 유지: region_id = account_id(shared PK)
-- =========================
CREATE TABLE regions (
                         region_id        INT PRIMARY KEY,
                         province         VARCHAR(20) NOT NULL,
                         city_county_gu   VARCHAR(20) NOT NULL,
                         beneficiary_count INT NOT NULL,

                         CONSTRAINT fk_accounts_to_regions
                             FOREIGN KEY (region_id)
                                 REFERENCES accounts(account_id)
);


-- =========================
-- 4. store_categories
-- =========================
CREATE TABLE store_categories (
                                  category_code VARCHAR(6) PRIMARY KEY,
                                  category_name VARCHAR(20) NOT NULL
);


-- =========================
-- 5. users
--    원문 구조 유지: user_id = account_id(shared PK)
-- =========================
CREATE TABLE users (
                       user_id         INT PRIMARY KEY,
                       category_code   VARCHAR(6) NULL,
                       role_type       user_role_type NOT NULL,
                       name            VARCHAR(20) NOT NULL,
                       email           VARCHAR(40) NOT NULL UNIQUE,
                       password_hash   VARCHAR(255) NOT NULL,
                       pin_code_hash   VARCHAR(255) NOT NULL,
                       region_id       INT NULL,
                       latitude        NUMERIC(8, 5) NULL,
                       longitude       NUMERIC(8, 5) NULL,

                       CONSTRAINT fk_accounts_to_users
                           FOREIGN KEY (user_id)
                               REFERENCES accounts(account_id),

                       CONSTRAINT fk_users_category
                           FOREIGN KEY (category_code)
                               REFERENCES store_categories(category_code),

                       CONSTRAINT fk_users_region
                           FOREIGN KEY (region_id)
                               REFERENCES regions(region_id)
);


-- =========================
-- 6. transactions
-- =========================
CREATE TABLE transactions (
                              transaction_id      INT PRIMARY KEY,
                              sender_id           INT NULL,
                              receiver_id         INT NULL,
                              transaction_type    transaction_type NOT NULL,
                              token_amount        NUMERIC(8, 3) NOT NULL,
                              period              CHAR(6) NOT NULL, -- yyyymm
                              onchain_tx_hash     VARCHAR(120) NOT NULL,
                              idempotency_key     VARCHAR(64) NOT NULL,
                              created_at          TIMESTAMP NOT NULL,
                              account_id          INT NULL,

                              CONSTRAINT uq_transactions_idempotency_key UNIQUE (idempotency_key),

                              CONSTRAINT fk_transactions_sender
                                  FOREIGN KEY (sender_id)
                                      REFERENCES users(user_id),

                              CONSTRAINT fk_transactions_receiver
                                  FOREIGN KEY (receiver_id)
                                      REFERENCES users(user_id),

                              CONSTRAINT fk_transactions_account
                                  FOREIGN KEY (account_id)
                                      REFERENCES accounts(account_id)
);


-- =========================
-- 7. fds_log
-- =========================
CREATE TABLE fds_log (
                         transaction_id INT PRIMARY KEY,
                         status         fds_status NOT NULL,
                         updated_at     TIMESTAMP NOT NULL,

                         CONSTRAINT fk_transactions_to_fds_log
                             FOREIGN KEY (transaction_id)
                                 REFERENCES transactions(transaction_id)
);


-- =========================
-- 8. statistics
--    지역별 통계를 저장하려면 복합 PK 권장
-- =========================
CREATE TABLE statistics (
                            stat_day            CHAR(6) NOT NULL, -- yymmdd
                            period              CHAR(6) NOT NULL, -- yyyymm
                            region_id           INT NOT NULL,
                            donation_sum        BIGINT NOT NULL, -- 현금
                            donation_count      INT NOT NULL,
                            token_usage_sum     NUMERIC(18, 3) NOT NULL, -- token
                            beneficiary_count   INT NOT NULL,
                            store_count         INT NOT NULL,

                            CONSTRAINT pk_statistics PRIMARY KEY (stat_day, region_id),

                            CONSTRAINT fk_statistics_region
                                FOREIGN KEY (region_id)
                                    REFERENCES regions(region_id)
);

ALTER TABLE users
ADD COLUMN bank_account VARCHAR(30);

