FROM node:20-alpine

RUN apk add --no-cache wget

WORKDIR /app

COPY package*.json ./
RUN npm install --legacy-peer-deps

COPY . .

RUN sed -i 's/\r//' start.sh && chmod +x start.sh

# Hardhat 로컬 노드용 포트
EXPOSE 8545

# 노드 시작 후 컨트랙트 자동 배포
CMD ["sh", "start.sh"]