# Ethereum Sepolia 배포 및 백엔드/프론트 연동 가이드

## 1) 목표
이 문서는 `blockchain` 컨트랙트를 **Sepolia**에 배포하고, 배포된 주소를 **Backend / Frontend**에 연결하는 절차를 정리합니다.

---

## 2) 사전 준비
- Sepolia ETH가 있는 배포 지갑
- RPC Provider 키 (Infura/Alchemy 등)
- Etherscan API Key
- Node.js/NPM 설치

---

## 3) blockchain/.env 작성
`blockchain/.env.example`를 복사해 `blockchain/.env`를 만듭니다.

```bash
cd blockchain
cp .env.example .env
```

`blockchain/.env` 필수 값:

```env
SEPOLIA_RPC_URL=https://sepolia.infura.io/v3/YOUR_INFURA_KEY
ETHERSCAN_API_KEY=your_etherscan_api_key
DEPLOYER_PRIVATE_KEY=0xYOUR_PRIVATE_KEY

# 선택값 (기본값 사용 가능)
DEPLOY_NETWORK=sepolia
BACKEND_ENV_PATH=../backend/.env
FRONTEND_ENV_PATH=../frontend/.env
```

> 주의: `DEPLOYER_PRIVATE_KEY`는 절대 Git에 커밋하지 마세요.

---

## 4) Sepolia 배포 실행
```bash
cd blockchain
npm install
npm run deploy:sepolia
```

배포 완료 시:
- `DonationToken`, `DonationPlatform` 주소 출력
- `blockchain/deployments/sepolia.json` 생성
- `backend/.env`, `frontend/.env` 자동 업데이트

---

## 5) 컨트랙트 검증(Etherscan)
`npm run deploy:sepolia` 결과 주소를 복사해 아래처럼 실행합니다.

### Token 검증
```bash
npx hardhat verify --network sepolia <TOKEN_ADDRESS>
```

### Platform 검증 (constructor 인자 필요: token address)
```bash
npx hardhat verify --network sepolia <PLATFORM_ADDRESS> <TOKEN_ADDRESS>
```

---

## 6) 백엔드 연결 방식
백엔드는 `backend/src/main/resources/application.properties`에서 아래 env를 읽습니다.

- `BLOCKCHAIN_RPC_URL`
- `BLOCKCHAIN_ADMIN_PRIVATE_KEY`
- `BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS`
- `BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS`
- `BLOCKCHAIN_CHAIN_ID`

`deploy.js`가 `backend/.env`에 값을 자동 주입하므로, 백엔드 실행 전 `backend/.env` 확인 후 시작하면 됩니다.

예시:
```env
BLOCKCHAIN_RPC_URL=https://sepolia.infura.io/v3/...
BLOCKCHAIN_ADMIN_PRIVATE_KEY=0x...
BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS=0x...
BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS=0x...
BLOCKCHAIN_CHAIN_ID=11155111
```

---

## 7) 프론트 연결 방식
`deploy.js`는 `frontend/.env`에 아래 값을 자동 반영합니다.

- `VITE_CONTRACT_ADDRESS` (DonationPlatform)
- `VITE_TOKEN_ADDRESS` (DonationToken)
- `VITE_WEB3_RPC_URL` (Sepolia RPC URL)
- `VITE_EXPLORER_URL` (`https://sepolia.etherscan.io`)

프론트를 다시 시작해야 반영됩니다.

```bash
cd frontend
npm run dev
```

---

## 8) 운영 시 체크리스트
- private key는 서버 비밀 관리 시스템(예: GitHub Actions Secret, Vault) 사용
- 배포 전후 동일 지갑 주소/nonce 확인
- `blockchain/deployments/sepolia.json`을 배포 산출물로 보관
- 백엔드/프론트 재기동 후 실제 tx hash로 Etherscan 조회 확인

---

## 9) 빠른 트러블슈팅
- **Invalid JSON-RPC**: `SEPOLIA_RPC_URL` 오타/쿼터 초과 확인
- **insufficient funds**: 배포 지갑 Sepolia ETH 충전 필요
- **backend tx 실패**: `BLOCKCHAIN_*` 주소와 체인 ID(`11155111`) 일치 여부 확인
- **frontend tx 링크 오류**: `VITE_EXPLORER_URL`이 sepolia 주소인지 확인
