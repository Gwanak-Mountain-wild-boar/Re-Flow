# 개발 환경 초기 세팅 가이드라인 (.env)

본 문서는 모노레포 아키텍처에서 각 프로젝트 별 `.env` 파일, 필수 변수 항목 및 개발 환경 요구사항을 정의합니다.

## 0. 필수 개발 환경 버전

- **Java**: 17 (권장: OpenJDK 17.0.x)
- **Node.js**: v20 이상 (권장: v20.x LTS)
- **npm**: 10.x 이상
- **Python**: 3.10 이상 (권장: 3.11.x)
- **Docker / Docker Compose**: 최신 안정화 버전

## 1. 공통 인프라 (Root 디렉토리)

- **위치**: `/`
- **파일 복사**: `cp .env.example .env`
- **용도**: `docker-compose.yml` 에서 사용할 환경 변수를 관리합니다.

```env
# /.env
POSTGRES_USER=ssafy
POSTGRES_PASSWORD=ssafy1234
POSTGRES_DB=donatedb
```

👉 **실행**: `docker-compose up -d` 로 DB(PostgreSQL), Redis 등을 백그라운드 실행

---

## 1. Backend (Spring Boot)

- **위치**: `/Backend` (또는 `backend/src/main/resources/application.properties` 에서 참조)
- **용도**: DB/Redis 접속, Web3j(블록체인), 보안키(JWT) 설정

*Spring의 `application.yml`이나 `application.properties`에서 환경변수로 매핑하여 사용합니다.*

```env
# /Backend/.env
DB_URL=jdbc:postgresql://localhost:5432/donatedb
DB_USERNAME=ssafy
DB_PASSWORD=ssafy1234

REDIS_HOST=localhost
REDIS_PORT=6379

JWT_SECRET=your_super_secret_jwt_key_here_for_development
JWT_EXPIRATION=3600000

# 블록체인 연동 (Hardhat 로컬)
WEB3J_NODE_URL=http://localhost:8545

# FDS 서버 호출용 Base URL
FDS_API_URL=http://localhost:8000
```


---

## 2. Frontend (Vite / React)

- **위치**: `/Frontend`
- **파일 복사**: `cp .env.example .env`
- **용도**: 프론트엔드가 백엔드 API, 블록체인 네트워크와 통신할 때 사용하는 변수

*Vite는 변수명이 `VITE_` 로 시작해야 브라우저에서 접근 가능합니다.*

```env
# /Frontend/.env
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_WEB3_RPC_URL=http://localhost:8545
# 계약 주소 등 운영/개발간 변경되는 변수 추가
VITE_CONTRACT_ADDRESS=0xYourContractAddressHere
```

---

## 3. Blockchain (Hardhat / Solidity)

- **위치**: `/blockchain`
- **파일 복사**: `cp .env.example .env`
- **용도**: 배포 스크립트나 검증(Verify)을 돌릴 때 필요한 프라이빗 키 및 API 키

```env
# /blockchain/.env
# 실제 테스트넷 배포용 노드 URL (Polygon Amoy / Mumbai 등)
MUMBAI_RPC_URL=https://rpc-amoy.polygon.technology/
POLYGONSCAN_API_KEY=your_polygonscan_api_key
DEPLOYER_PRIVATE_KEY=0xYourPrivateKeyWithout0xForDeployment
```

---

## 4. FDS (FastAPI)

- **위치**: `/FDS`
- **용도**: 사기 탐지 시스템, 필요시 DB 접속 등

```env
# /FDS/.env
# 필요시에만 백엔드와 동일하게 DB 조회 가능
DB_URL=postgresql://ssafy:ssafy1234@localhost:5432/donatedb

# 통신 토큰 / 시크릿 (필요 시)
SECRET_KEY=fastapi_secret_key
```

---

## 5. 포트 번호 요약 및 GUI 툴

로컬에서 모든 시스템을 동시에 구동할 때 포트 충돌이 없도록 다음과 같이 분배합니다.
- **인프라 DB** (PostgreSQL): `5432` / (Redis): `6379`
- **인프라 GUI**:
  - `Redis Commander` (Redis 관리): `http://localhost:8081`
- **블록체인 Node** (로컬): `8545`
- **Backend** (Spring Boot): `8080`
- **FDS** (FastAPI): `8000`
- **Frontend** (Vite): `5173`

---

## 6. 전체 실행 명령어 가이드 (Local Development)

새 터미널을 여러 개 열어 각 프로젝트별로 아래 명령어들을 실행하세요.

### 1) 인프라 실행 (루트 폴더)
```bash
# PostgreSQL, Redis 컨테이너 백그라운드 실행
docker-compose up -d

# 로그 확인 시:
docker-compose logs -f
```

### 2) 블록체인 로컬 네트워크 및 배포 (`/blockchain`)
```bash
cd blockchain
# 의존성 설치 (초기 1회)
npm install --no-audit

# 1번 터미널: 로컬 블록체인 네트워크 구동 (포트 8545 유지)
npx hardhat node

# 2번 터미널: 스마트 컨트랙트 배포 (hardhat 로컬 네트워크를 띄운 상태에서 새로운 터미널을 열고 실행)
cd blockchain
npx hardhat run scripts/deploy.js --network localhost
```
*Tip: 이제 스크립트 실행 시 출력된 배포 주소(Contract Address)가 Frontend의 `.env` 파일 `VITE_CONTRACT_ADDRESS` 에 자동으로 덮어쓰기 됩니다! 복사/붙여넣기 할 필요 없습니다.*

### 3) Backend 실행 (`/backend`)
```bash
cd backend
# (옵션) 빌드 및 테스트 확인
./gradlew clean build 

# Spring Boot 서버 실행 (포트 8080)
./gradlew bootRun
```
*Windows의 경우 `./gradlew` 대신 `.\gradlew.bat` 사용*

### 4) FDS 실행 (`/fds`)
```bash
cd fds
# 가상환경 생성 및 활성화 (초기 1회)
python -m venv .venv

# Windows
source .venv/Scripts/activate
# Mac/Linux
source .venv/bin/activate

# 의존성 설치
pip install -r requirements.txt

# FastAPI 서버 실행 (자동 재기동, 포트 8000)
uvicorn app.main:app --reload --port 8000
```
*Tip: 브라우저에서 `http://localhost:8000/docs` 로 접속하여 API 문서를 확인할 수 있습니다.*

### 5) Frontend 실행 (`/frontend`)
```bash
cd frontend
# 의존성 설치 (초기 1회)
npm install

# Vite 개발 서버 실행 (포트 5173)
npm run dev
```

---

## 요약 프로세스

1. `docker-compose up -d`
2. `npx hardhat node`
3. `./gradlew bootRun` (Backend)
4. `uvicorn app.main:app --reload` (FDS)
5. `npm run dev` (Frontend)
