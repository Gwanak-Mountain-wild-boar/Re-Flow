INSERT INTO accounts (
    account_id,
    account_type,
    status,
    encrypted_wallet_key,
    wallet_address,
    created_at,
    updated_at,
    deleted_at
)
VALUES
    (11680, 'REGION', 'ACTIVATED', 'seed-key-11680', 'seed-wallet-11680', NOW(), NOW(), NULL),
    (26110, 'REGION', 'ACTIVATED', 'seed-key-26110', 'seed-wallet-26110', NOW(), NOW(), NULL)
ON CONFLICT (account_id) DO NOTHING;

INSERT INTO regions (
    region_id,
    province,
    city_county_gu,
    beneficiary_count
)
VALUES
    (11680, '서울특별시', '강남구', 0),
    (26110, '부산광역시', '중구', 0)
ON CONFLICT (region_id) DO NOTHING;

INSERT INTO store_categories (
    category_code,
    category_name
)
VALUES
    ('STORE1', '가게'),
    ('FOOD01', '음식점'),
    ('CAFE01', '카페')
ON CONFLICT (category_code) DO NOTHING;
