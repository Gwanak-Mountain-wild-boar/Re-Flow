# 리플로우 FDS

리플로우(Re:Flow) 플랫폼의 이상 거래 탐지 서비스입니다.  
수혜자-가맹점 간 토큰 결제 거래를 월간 배치로 분석하여 공모 패턴을 탐지합니다.

---

## 디렉토리 구조

```
fds/
├── app/
│   ├── main.py                 FastAPI 서버 (배치 API 엔드포인트)
│   ├── dqn_model.py            DQN 에이전트 및 신경망 구조
│   ├── feature_engineering.py  DB 집계값 → 17개 특징 벡터 변환
│   ├── reward_function.py      보상 함수 (학습용)
│   ├── trainer.py              DQN 학습기
│   ├── evaluator.py            성능 평가기
│   └── data_generator.py       시뮬레이션 학습 데이터 생성기 (로컬 전용)
├── models/                     학습된 모델 파일
├── data/                       학습 데이터 CSV (git 제외)
├── tests/
│   ├── test_main.py            API 단위 테스트
│   └── TEST_GUIDE.md           테스트 실행 가이드
├── .env.example                환경 변수 템플릿
├── requirements.txt            서버 의존성
└── README.md
```

---

## 빠른 시작

모델 파일(`models/fds_model.weights.h5`)이 포함되어 있으므로 별도 학습 없이 바로 서버를 실행할 수 있습니다.

### 가상환경 생성 및 서버 실행

> 아래 명령어는 모두 **`S14P21A103/`** 디렉토리에서 실행합니다.

**Windows (PowerShell)**

```powershell
python -m venv fds/.venv
fds\.venv\Scripts\Activate.ps1
pip install -r fds/requirements.txt
uvicorn --app-dir fds/app main:app --reload
```

**Unix / Git Bash**

```bash
python -m venv fds/.venv
source fds/.venv/bin/activate
pip install -r fds/requirements.txt
uvicorn --app-dir fds/app main:app --reload
```

서버: http://127.0.0.1:8000 / API 문서: http://127.0.0.1:8000/docs

### 환경 변수 설정

```bash
cp fds/.env.example fds/.env
# fds/.env 파일을 열어 DB_URL, MODEL_PATH 실제 값 입력
```

### 모델 재학습 (선택사항)

모델을 새로 학습하고 싶은 경우에만 실행합니다.

```bash
# 학습 데이터 생성
python fds/app/data_generator.py

# 모델 학습
FDS_ENV=local python fds/app/trainer.py

# 성능 평가
FDS_ENV=local python fds/app/evaluator.py --model-path fds/models/fds_model.weights.h5
```

---

## API

### GET /health

서버 및 모델 로드 상태 확인

```json
{
  "status": "ok",
  "model_loaded": true,
  "model_path": "models/fds_model.weights.h5"
}
```

### POST /fds/batch/analyze

월별 일괄 이상 탐지. Spring 스케줄러가 월말 정산 배치 전에 호출합니다.

**Request**
```json
{ "period": "202603" }
```

**Response**
```json
{
  "period": "202603",
  "analyzedCount": 1,
  "results": [
    {
      "transactionId": 10001,
      "action": "APPROVE",
      "actionId": 0,
      "riskScore": 0.12,
      "qValues": [2.34, -1.05, -3.21]
    }
  ]
}
```

| action | FDS Log 상태 | 정산 포함 여부 |
|---|---|---|
| `APPROVE` | `APPROVED` | 포함 |
| `MANUAL_REVIEW` | `REJECTED` | 제외 후 운영자 검토 |
| `BLOCK` | `REJECTED` | 제외 확정 |

---

## 배치 처리 순서

Spring 스케줄러에서 아래 순서를 반드시 지켜야 합니다.

```
① POST /fds/batch/analyze   → FDS 판정 및 FDS Log 저장
② BLOCK 비율 집계 및 계정 차단 처리 (Spring)
③ 정산 배치 실행 (FDS Log.상태 = APPROVED 건만 집계)
```

자세한 내용은 `Batch_API_v4` 명세서를 참고하세요.

---

## 테스트

```bash
TF_CPP_MIN_LOG_LEVEL=3 pytest fds/tests/test_main.py -v
```

모델 파일 및 DB 연결 없이 실행 가능합니다.  
상세 내용은 `tests/TEST_GUIDE.md`를 참고하세요.

---

## 환경 변수

| 변수 | 설명 | 기본값 |
|---|---|---|
| `DB_URL` | PostgreSQL 연결 URL | - |
| `MODEL_PATH` | 모델 파일 경로 | `models/fds_model.weights.h5` |
| `FDS_ENV` | 실행 환경 (`local` 설정 시 tqdm 활성화) 