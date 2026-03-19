# Blockchain Internal API 명세서

> Base URL: `/blockchain`  
> 모든 Write 요청은 관리자 지갑이 트랜잭션에 서명합니다.  
> `amount` 필드 단위: 원화와 1:1 (1,000원 = 1.000 DNT, decimals=3)

---

## 목차

| # | 기능 | Method | Endpoint | 컨트랙트 함수 |
|---|---|---|---|---|
| 1 | 지갑 발급 | POST | `/wallet/create` | — |
| 2 | 역할 부여 | POST | `/wallet/role` | `setRole` |
| 3 | 토큰 발행 | POST | `/mint` | `buyDonationToken` |
| 4 | 토큰 환불 소각 | POST | `/refund` | `refundDonorToken` |
| 5 | 지역 기부 | POST | `/donate/region` | `donateToRegion` |
| 6 | 기부 취소 | POST | `/donate/region/cancel` | `cancelRegionDonation` |
| 7 | 기부 단건 확정 | POST | `/donate/region/confirm` | `confirmRegionDonation` |
| 8 | 기부 일괄 확정 | POST | `/donate/region/confirm/batch` | `confirmRegionDonationBatch` |
| 9 | 지역 풀 초기화 | POST | `/region/setup` | `setupRegionPool` |
| 10 | 지역 자금 수집 [1단계] | POST | `/region/collect` | `collectRegionFunds` |
| 11 | 수혜자 청크 분배 [2단계] | POST | `/region/distribute/chunk` | `distributeChunk` |
| 12 | 분배 완료 처리 [3단계] | POST | `/region/distribute/finalize` | `finalizeDistribution` |
| 13 | 토큰 결제 | POST | `/spend` | `spendAtStore` |
| 14 | 결제 취소 | POST | `/spend/cancel` | `cancelSpend` |
| 15 | 정산 요청 | POST | `/settlement/request` | `requestSettlement` |
| 16 | 정산 승인 | POST | `/settlement/approve` | `approveSettlement` |
| 17 | 정산 소각 | POST | `/settlement` | `paySettlement` |
| 18 | 기부자 잔액 조회 | GET | `/balance/{address}` | `balanceOf` |
| 19 | 상점 누적 잔액 조회 | GET | `/merchant/{address}/accrued` | `storeAccrued` |
| 20 | 수혜자 배분 현황 조회 | GET | `/allocations/{regionId}/{address}` | `allocations` |
| 21 | 지역 풀 현황 조회 | GET | `/regionPools/{regionId}` | `regionPools` |
| 22 | 토큰 통계 조회 | GET | `/stats` | 이벤트 로그 집계 |

---

## 1. 지갑 발급

`POST /blockchain/wallet/create` | write | 서버 생성 (온체인 X)

# 백 → 블록체인

수탁형 지갑(PrivateKey / Address) 쌍을 서버에서 생성합니다. 온체인 트랜잭션 없음.

## 블록체인 요청

없음 (Request Body 불필요)

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| address | string | 생성된 지갑 주소 |
| privateKey | string | 생성된 개인키 (서버에서 보관) |

```json
{
  "address": "0xAbCd...1234",
  "privateKey": "0xPrivateKey..."
}
```

---

## 2. 역할 부여

`POST /blockchain/wallet/role` | write | `setRole(address account, Role role)`

# 백 → 블록체인

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| account | address | 역할을 부여할 지갑 주소 |
| role | uint8 | 1: DONOR / 2: BENEFICIARY / 3: STORE / 4: PLATFORM |

## 블록체인 요청

```json
{
  "account": "0xUserWalletAddress",
  "role": 1
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |

```json
{
  "status": true,
  "transactionHash": "0xabc..."
}
```

---

## 3. 토큰 발행

`POST /blockchain/mint` | write | `buyDonationToken(address donor, uint256 amount)`

# 백 → 블록체인

PG 결제 확인 후 기부자 지갑에 DNT 토큰을 발행합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donor | address | 토큰을 수령할 기부자 지갑 주소 |
| amount | uint256 | 발행할 토큰 수량 (원화와 1:1) |

## 블록체인 요청

```json
{
  "donor": "0xDonorWallet",
  "amount": "50000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |
| events.DonationTokenPurchased.donor | string | 토큰을 받은 기부자 주소 |
| events.DonationTokenPurchased.coinAmount | number | 원화 결제 금액 |
| events.DonationTokenPurchased.tokenAmount | number | 발행된 토큰 수량 |

```json
{
  "status": true,
  "transactionHash": "0xabc...",
  "events": {
    "DonationTokenPurchased": {
      "donor": "0xDonorWallet",
      "coinAmount": 50000,
      "tokenAmount": 50000
    }
  }
}
```

---

## 4. 토큰 환불 소각

`POST /blockchain/refund` | write | `refundDonorToken(address donor, uint256 amount)`

# 백 → 블록체인

기부자가 아직 기부하지 않은 보유 토큰을 원화 환불 처리할 때 호출합니다.  
백엔드에서 오프체인 원화 환불을 먼저 처리한 뒤 이 API를 호출하여 온체인 토큰을 소각합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donor | address | 환불받을 기부자 지갑 주소 |
| amount | uint256 | 소각할 토큰 수량 (환불 금액) |

## 블록체인 요청

```json
{
  "donor": "0xDonorWallet",
  "amount": "10000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |

```json
{
  "status": true,
  "transactionHash": "0xabc..."
}
```

---

## 5. 지역 기부

`POST /blockchain/donate/region` | write | `donateToRegion(address donor, uint256 regionId, uint256 amount)`

# 백 → 블록체인

기부자가 특정 지역 풀로 토큰을 기부합니다. 기부 후 상태는 `PENDING`이며 플랫폼 확정 전까지 취소 가능합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donor | address | 기부자 지갑 주소 |
| regionId | uint256 | 기부할 지역 ID |
| amount | uint256 | 기부할 토큰 수량 |

## 블록체인 요청

```json
{
  "donor": "0xDonorWallet",
  "regionId": 11010,
  "amount": "10000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |
| events.DonatedToRegion.donationId | number | 생성된 기부 내역 ID |
| events.DonatedToRegion.donor | string | 기부자 주소 |
| events.DonatedToRegion.regionId | number | 기부한 지역 ID |
| events.DonatedToRegion.amount | number | 기부한 토큰 수량 |

```json
{
  "status": true,
  "transactionHash": "0xabc...",
  "events": {
    "DonatedToRegion": {
      "donationId": 1,
      "donor": "0xDonorWallet",
      "regionId": 11010,
      "amount": 10000
    }
  }
}
```

---

## 6. 기부 취소

`POST /blockchain/donate/region/cancel` | write | `cancelRegionDonation(address donor, uint256 donationId)`

# 백 → 블록체인

`PENDING` 상태의 기부를 취소하고 토큰을 기부자에게 환불합니다. `CONFIRMED` 이후에는 취소 불가합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donationId | uint256 | 취소할 기부 내역 ID |

## 블록체인 요청

```json
{
  "donationId": 15
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |
| events.RegionDonationCancelled.donationId | number | 취소된 기부 ID |
| events.RegionDonationCancelled.donor | string | 기부자 주소 |

```json
{
  "status": true,
  "transactionHash": "0xabc...",
  "events": {
    "RegionDonationCancelled": {
      "donationId": 15,
      "donor": "0xDonorWallet"
    }
  }
}
```

---

## 7. 기부 단건 확정

`POST /blockchain/donate/region/confirm` | write | `confirmRegionDonation(uint256 donationId)`

# 백 → 블록체인

`PENDING` 상태의 기부를 `CONFIRMED`로 확정하고 해당 지역 풀 잔액에 반영합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donationId | uint256 | 확정할 기부 내역 ID |

## 블록체인 요청

```json
{
  "donationId": 1
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| donationId | number | 확정된 기부 ID |
| regionId | number | 해당 지역 ID |
| amount | number | 확정된 기부 금액 |

```json
{
  "donationId": 1,
  "regionId": 11010,
  "amount": 10000
}
```

---

## 8. 기부 일괄 확정

`POST /blockchain/donate/region/confirm/batch` | write | `confirmRegionDonationBatch(uint256[] donationIds)`

# 백 → 블록체인

`PENDING` 기부 여러 건을 한 번에 확정합니다. `PENDING`이 아닌 건은 자동 스킵됩니다.  
`collectRegionFunds` 호출 직전에 미확정 기부들을 일괄 처리할 때 사용합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| donationIds | uint256[] | 확정할 기부 내역 ID 배열 |

## 블록체인 요청

```json
{
  "donationIds": [1, 2, 3, 4, 5]
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |

```json
{
  "status": true,
  "transactionHash": "0xabc..."
}
```

---

## 9. 지역 풀 초기화

`POST /blockchain/region/setup` | write | `setupRegionPool(uint256 regionId, uint256 minThreshold)`

# 백 → 블록체인

특정 지역의 기부 풀을 초기화하고 최소 목표액을 설정합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 초기화할 지역 ID |
| minThreshold | uint256 | 분배를 위한 최소 모금 목표액 |

## 블록체인 요청

```json
{
  "regionId": 11010,
  "minThreshold": "1000000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |

```json
{
  "status": true,
  "transactionHash": "0xabc..."
}
```

---

## 10. 지역 자금 수집 [분배 1단계]

`POST /blockchain/region/collect` | write | `collectRegionFunds(uint256 regionId)`

# 백 → 블록체인

확정된 기부금과 이월 잔액을 합산하여 분배용으로 잠급니다.  
최소 목표액 미달 시 자동으로 이월(`CARRIED_OVER`) 처리되고 종료됩니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 처리할 지역 ID |

## 블록체인 요청

```json
{
  "regionId": 11010
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| txHash | string | 트랜잭션 해시 |
| regionId | number | 처리된 지역 ID |
| amount | number | 잠긴(COLLECTED) 또는 이월(CARRIED_OVER) 금액 |
| status | string | `COLLECTED`: 분배 진행 가능 / `CARRIED_OVER`: 최소 목표액 미달 이월 |

```json
{
  "txHash": "0xabc...",
  "regionId": 11010,
  "amount": 500000,
  "status": "COLLECTED"
}
```

> 최소 목표액 미달 시:
```json
{
  "txHash": "0xabc...",
  "regionId": 11010,
  "amount": 300000,
  "status": "CARRIED_OVER"
}
```

---

## 11. 수혜자 청크 분배 [분배 2단계]

`POST /blockchain/region/distribute/chunk` | write | `distributeChunk(uint256 regionId, address[] beneficiaries, uint256 amountPerPerson)`

# 백 → 블록체인

백엔드에서 계산한 1인당 금액으로 수혜자 배열에 토큰을 분배합니다.  
수혜자가 많을 경우 청크로 나눠 반복 호출 가능합니다. 첫 호출 시 1인당 금액이 고정되며 이후 호출에서 다른 값 입력 시 revert됩니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 처리할 지역 ID |
| beneficiaries | address[] | 이번 청크의 수혜자 지갑 주소 목록 |
| amountPerPerson | uint256 | 수혜자 1인당 지급할 토큰 금액 (백엔드에서 계산) |

## 블록체인 요청

```json
{
  "regionId": 11010,
  "beneficiaries": ["0xBene1", "0xBene2", "0xBene3"],
  "amountPerPerson": "1000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| txHash | string | 트랜잭션 해시 |
| regionId | number | 처리된 지역 ID |
| count | number | 이번 청크에서 분배된 수혜자 수 |
| amountPerPerson | number | 1인당 지급된 토큰 금액 |

```json
{
  "txHash": "0xabc...",
  "regionId": 11010,
  "count": 3,
  "amountPerPerson": 1000
}
```

---

## 12. 분배 완료 처리 [분배 3단계]

`POST /blockchain/region/distribute/finalize` | write | `finalizeDistribution(uint256 regionId)`

# 백 → 블록체인

모든 청크 분배 완료 후 호출합니다. 짜투리 잔액은 다음 회차로 이월되고 분배 상태가 종료됩니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 처리할 지역 ID |

## 블록체인 요청

```json
{
  "regionId": 11010
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| events.RegionDistributed.regionId | number | 처리된 지역 ID |
| events.RegionDistributed.totalAmount | number | 이번 회차 총 분배 금액 |
| events.RegionDistributed.perPerson | number | 1인당 지급 금액 |
| events.RegionDistributed.leftoverAmount | number | 이월된 짜투리 잔액 |

```json
{
  "events": {
    "RegionDistributed": {
      "regionId": 11010,
      "totalAmount": 3000,
      "perPerson": 1000,
      "leftoverAmount": 0
    }
  }
}
```

---

## 13. 토큰 결제

`POST /blockchain/spend` | write | `spendAtStore(address beneficiary, uint256 regionId, address store, uint256 amount)`

# 백 → 블록체인

수혜자가 배분받은 예산 내에서 등록된 상점에 토큰으로 결제합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| beneficiary | address | 결제하는 수혜자 지갑 주소 |
| regionId | uint256 | 배분받은 지역 ID |
| store | address | 결제받을 상점 지갑 주소 |
| amount | uint256 | 결제할 토큰 금액 |

## 블록체인 요청

```json
{
  "beneficiary": "0xBeneficiaryWallet",
  "regionId": 11010,
  "store": "0xStoreWallet",
  "amount": "8000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| status | boolean | 트랜잭션 성공 여부 |
| transactionHash | string | 트랜잭션 해시 |
| events.Spent.spendId | number | 생성된 결제 내역 ID |
| events.Spent.beneficiary | string | 수혜자 주소 |
| events.Spent.store | string | 상점 주소 |
| events.Spent.regionId | number | 지역 ID |
| events.Spent.amount | number | 결제 금액 |

```json
{
  "status": true,
  "transactionHash": "0xabc...",
  "events": {
    "Spent": {
      "spendId": 1,
      "beneficiary": "0xBeneficiaryWallet",
      "store": "0xStoreWallet",
      "regionId": 11010,
      "amount": 8000
    }
  }
}
```

---

## 14. 결제 취소

`POST /blockchain/spend/cancel` | write | `cancelSpend(address caller, uint256 spendId)`

# 백 → 블록체인

완료된 결제를 취소하여 수혜자 잔액을 복구하고 상점 누적 수익을 차감합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| spendId | uint256 | 취소할 결제 내역 ID |

## 블록체인 요청

```json
{
  "spendId": 1
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| spendId | number | 취소된 결제 ID |
| initiator | string | 취소를 실행한 주소 (관리자 지갑) |

```json
{
  "spendId": 1,
  "initiator": "0xAdminWallet"
}
```

---

## 15. 정산 요청

`POST /blockchain/settlement/request` | write | `requestSettlement(address store, uint256 amount)`

# 백 → 블록체인

상점이 누적된 결제 수익 중 일부 또는 전액에 대해 원화 정산을 요청합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| store | address | 정산 요청 상점 지갑 주소 |
| amount | uint256 | 정산 신청할 토큰 금액 |

## 블록체인 요청

```json
{
  "merchant": "0xMerchantWallet",
  "amount": "50000"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| settlementId | number | 생성된 정산 요청 ID |
| merchant | string | 상점 지갑 주소 |
| amount | number | 정산 신청 금액 |

```json
{
  "settlementId": 1,
  "merchant": "0xMerchantWallet",
  "amount": 50000
}
```

---

## 16. 정산 승인

`POST /blockchain/settlement/approve` | write | `approveSettlement(uint256 settlementId)`

# 백 → 블록체인

플랫폼 운영사가 상점의 정산 요청을 승인 상태로 변경합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| settlementId | uint256 | 승인할 정산 요청 ID |

## 블록체인 요청

```json
{
  "settlementId": 1
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| settlementId | number | 정산 ID |
| merchant | string | 상점 지갑 주소 |
| totalAmount | number | 정산 금액 |

```json
{
  "settlementId": 1,
  "merchant": "0xMerchantWallet",
  "totalAmount": 50000
}
```

---

## 17. 정산 소각 처리

`POST /blockchain/settlement` | write | `paySettlement(uint256 settlementId)`

# 백 → 블록체인

오프체인 원화 지급 완료 후 호출합니다. 승인된 정산에 해당하는 토큰을 소각합니다.

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| settlementId | string | 소각 처리할 정산 요청 ID |

## 블록체인 요청

```json
{
  "settlementId": "1"
}
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| settlementId | number | 정산 ID |
| merchant | string | 상점 지갑 주소 |
| totalAmount | number | 소각된 토큰 금액 |

```json
{
  "settlementId": 1,
  "merchant": "0xMerchantWallet",
  "totalAmount": 50000
}
```

---

## 18. 기부자 잔액 조회

`GET /blockchain/balance/{address}` | read | `balanceOf(address account)`

# 백 → 블록체인

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| address | address | 조회할 기부자 지갑 주소 (Path Variable) |

## 블록체인 요청

```
GET /blockchain/balance/0xDonorWallet
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| returnValue | number | 기부자의 ERC-20 토큰 잔액 |

```json
{
  "returnValue": 40000
}
```

---

## 19. 상점 누적 잔액 조회

`GET /blockchain/merchant/{address}/accrued` | read | `storeAccrued(address)`

# 백 → 블록체인

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| address | address | 조회할 상점 지갑 주소 (Path Variable) |

## 블록체인 요청

```
GET /blockchain/merchant/0xMerchantWallet/accrued
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| returnValue | number | 상점에 누적된 미정산 토큰 금액 |

```json
{
  "returnValue": 125000
}
```

---

## 20. 수혜자 배분 현황 조회

`GET /blockchain/allocations/{regionId}/{beneficiaryAddress}` | read | `allocations(uint256, address)`

# 백 → 블록체인

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 조회할 지역 ID (Path Variable) |
| beneficiaryAddress | address | 조회할 수혜자 지갑 주소 (Path Variable) |

## 블록체인 요청

```
GET /blockchain/allocations/11010/0xBeneficiaryWallet
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| totalAllocated | number | 누적 부여받은 총 금액 |
| spent | number | 이미 사용한 금액 |
| available | number | 실제 사용 가능한 잔여 금액 (totalAllocated - spent) |
| exists | boolean | 배분 정보 존재 여부 |

```json
{
  "totalAllocated": 3000,
  "spent": 1000,
  "available": 2000,
  "exists": true
}
```

---

## 21. 지역 풀 현황 조회

`GET /blockchain/regionPools/{regionId}` | read | `regionPools(uint256 regionId)`

# 백 → 블록체인

## 블록체인 호출 파라미터

| Field | Type | Description |
| --- | --- | --- |
| regionId | uint256 | 조회할 지역 ID (Path Variable) |

## 블록체인 요청

```
GET /blockchain/regionPools/11010
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| minThreshold | number | 분배를 위한 최소 모금 목표액 |
| currentBalance | number | 확정된 기부금 잔액 (분배 대기 중) |
| carryOverBalance | number | 이월 잔액 |
| pendingAmount | number | 아직 confirm/cancel 되지 않은 PENDING 기부 총액 |
| active | boolean | 풀 활성화 여부 |

```json
{
  "minThreshold": 1000000,
  "currentBalance": 450000,
  "carryOverBalance": 50000,
  "pendingAmount": 20000,
  "active": true
}
```

---

## 22. 토큰 통계 조회

`GET /blockchain/stats` | read | 이벤트 로그 집계

# 백 → 블록체인

전체 토큰 발행량, 소각량, 수혜자 분배 누적액을 이벤트 로그에서 집계합니다.

## 블록체인 요청

```
GET /blockchain/stats
```

## 블록체인 응답

| Field | Type | Description |
| --- | --- | --- |
| totalMinted | string | 전체 발행된 토큰 총량 |
| totalBurned | string | 전체 소각된 토큰 총량 (정산 + 환불) |
| distributedToRegions | string | 수혜자에게 실제 분배된 누적 금액 |

```json
{
  "totalMinted": "1000000",
  "totalBurned": "200000",
  "distributedToRegions": "500000"
}
```

---

## 에러 응답 형식

Write API에서 오류 발생 시 공통 형식:

```json
{
  "status": false,
  "error": "오류 메시지"
}
```

Read API에서 오류 발생 시 HTTP 500 반환.
