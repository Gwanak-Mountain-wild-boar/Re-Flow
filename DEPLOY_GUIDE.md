# EC2 인프라 무에서 유로 구축하기 (수동 타이핑용 가이드)

현재 구성을 서버(`ec2`)에서 처음부터 직접 쳐서 올려야 하는 상황에 맞춘 **Copy & Paste 전용 가이드**입니다.
작업 디렉토리인 `/home/ubuntu/infra` 위치에서 아래 명령어들을 그대로 복사+붙여넣기하여 실행하세요.

---

## 1. 사전 준비 (작업 폴더 및 네트워크)

```bash
# 1. 작업할 디렉토리 생성 및 이동
mkdir -p /home/ubuntu/infra
cd /home/ubuntu/infra

# 2. 컴포즈간 통신할 공용 네트워크 생성
sudo docker network create s14p21a103_network
```

---

## 2. 필수 파일들 직접 생성하기

`/home/ubuntu/infra` 폴더 안에서 다음 파일들을 차례대로 만듭니다.

### 파일 1: `.env` (환경 변수)
터미널에 아래 블록을 통째로 복사해서 붙여넣습니다. (비밀번호 등은 필요시 수정하세요)
```bash
cat << 'EOF' > .env
DOMAIN_NAME=j14a103.p.ssafy.io

POSTGRES_USER=ssafy
POSTGRES_PASSWORD=ssafy1234
POSTGRES_DB=donatedb

REDIS_PASSWORD=ssafyredis123
REDIS_COMMANDER_USER=admin
REDIS_COMMANDER_PASSWORD=admin123
