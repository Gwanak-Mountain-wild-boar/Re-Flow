FROM node:20-alpine

WORKDIR /app

COPY package*.json ./
RUN npm install

COPY . .

# Hardhat 로컬 노드용 포트
EXPOSE 8545

# 호스트(0.0.0.0) 외부망 연결 허용 옵션을 주어 도커 네트워크 외부/내부 모두에서 접근 가능하도록 실행
CMD ["npx", "hardhat", "node", "--hostname", "0.0.0.0"]