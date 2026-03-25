pipeline {
    agent any
    tools {
        nodejs 'Node.js 20' 
        jdk 'jdk-17'
    }

    // ───────────────────────────────────────────────────────────
    // 환경 변수 (Jenkins Credentials)
    // ───────────────────────────────────────────────────────────
    environment {
        // Domain
        DOMAIN_NAME = credentials('DOMAIN_NAME')

        // Frontend
        VITE_WEB3_RPC_URL = credentials('VITE_WEB3_RPC_URL')
        VITE_API_BASE_URL = credentials('VITE_API_BASE_URL')

        // Database
        POSTGRES_USER = credentials('POSTGRES_USER')
        POSTGRES_PASSWORD = credentials('POSTGRES_PASSWORD')
        POSTGRES_DB = credentials('POSTGRES_DB')

        // Redis
        REDIS_PASSWORD = credentials('REDIS_PASSWORD')
        REDIS_COMMANDER_USER = credentials('REDIS_COMMANDER_USER')
        REDIS_COMMANDER_PASSWORD = credentials('REDIS_COMMANDER_PASSWORD')

        // Security
        JWT_SECRET = credentials('JWT_SECRET')

        // Blockchain (Hardhat 배포 후 얻게 된 주소 및 관리자 정보)
        BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS = credentials('BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS')
        BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS = credentials('BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS')
        BLOCKCHAIN_RPC_URL = credentials('BLOCKCHAIN_RPC_URL')
        BLOCKCHAIN_ADMIN_PRIVATE_KEY = credentials('BLOCKCHAIN_ADMIN_PRIVATE_KEY')
        BLOCKCHAIN_CHAIN_ID = credentials('BLOCKCHAIN_CHAIN_ID')

        // FDS 연동용
        FDS_API_URL = "http://fds:8000"
    }

    stages {
        // ═══════════════════════════════════════════════════════
        // Stage 1: 코드 체크아웃
        // ═══════════════════════════════════════════════════════
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    def currentBranch = env.BRANCH_NAME ?: env.GIT_BRANCH ?: sh(script: "git rev-parse --abbrev-ref HEAD", returnStdout: true).trim()
                    echo "✅ 코드 체크아웃 완료 | Branch: ${currentBranch}"
                }
            }
        }

        // ═══════════════════════════════════════════════════════
        // Stage 2: Frontend 빌드
        // ═══════════════════════════════════════════════════════
        stage('Build Frontend') {
            steps {
                dir('frontend') {
                    sh '''
                        echo "📝 [FE] 환경변수 생성..."
                        cat > .env.production << EOF
VITE_WEB3_RPC_URL=${VITE_WEB3_RPC_URL}
VITE_API_BASE_URL=${VITE_API_BASE_URL}
EOF
                    '''
                }
                echo "✅ [FE] .env.production 생성 완료 (빌드는 Docker 멀티스테이지에서 처리)"
            }
        }

        // ═══════════════════════════════════════════════════════
        // Stage 3: Backend 빌드
        // ═══════════════════════════════════════════════════════
        stage('Build Backend') {
            steps {
                dir('backend') {
                    sh '''
                        echo "🔨 [BE] Gradle 빌드..."
                        chmod +x gradlew
                        ./gradlew clean bootJar -x test --no-daemon
                    '''
                    echo "✅ [BE] 빌드 완료"
                }
            }
        }

        // ═══════════════════════════════════════════════════════
        // Stage 4: Docker Compose 배포
        // ═══════════════════════════════════════════════════════
        stage('Deploy') {
            steps {
                sh '''
                    echo "📝 .env 파일 생성..."
                    cat > .env << EOF
DOMAIN_NAME=${DOMAIN_NAME}
POSTGRES_USER=${POSTGRES_USER}
POSTGRES_PASSWORD=${POSTGRES_PASSWORD}
POSTGRES_DB=${POSTGRES_DB}
REDIS_PASSWORD=${REDIS_PASSWORD}
REDIS_COMMANDER_USER=${REDIS_COMMANDER_USER}
REDIS_COMMANDER_PASSWORD=${REDIS_COMMANDER_PASSWORD}
JWT_SECRET=${JWT_SECRET}
JWT_EXPIRATION=${JWT_EXPIRATION:-3600000}
FDS_API_URL=${FDS_API_URL:-http://fds:8000}
DB_URL=jdbc:postgresql://db:5432/${POSTGRES_DB}

# 블록체인 등록 정보
BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS=${BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS}
BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS=${BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS}
BLOCKCHAIN_RPC_URL=${BLOCKCHAIN_RPC_URL}
BLOCKCHAIN_ADMIN_PRIVATE_KEY=${BLOCKCHAIN_ADMIN_PRIVATE_KEY}
BLOCKCHAIN_CHAIN_ID=${BLOCKCHAIN_CHAIN_ID}
EOF


                    echo "🐳 Docker Compose 준비..."
                    # docker-compose가 없거나 실행 권한이 없는 경우를 막기 위해 임시 다운로드 설치
                    curl -L "https://github.com/docker/compose/releases/download/v2.24.5/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
                    chmod +x /usr/local/bin/docker-compose

                    echo "🐳 Docker Compose 배포..."

                    echo "🛑 기존 애플리케이션 컨테이너 정리..."
                    docker ps -a --format "{{.Names}}" | grep -E "backend|frontend|fds" | xargs -r docker rm -f
                    
                    # 배포용 docker-compose.app.yml 을 사용하여 앱 컨테이너들만 재시작
                    docker-compose -f docker-compose.app.yml --env-file .env up -d --build backend frontend fds
                    
                    echo "🧹 이미지 정리..."
                    docker image prune -f
                '''
                echo "✅ 배포 완료"
            }
        }

        // ═══════════════════════════════════════════════════════
        // Stage 5: 헬스체크
        // ═══════════════════════════════════════════════════════
        stage('Health Check') {
            steps {
                sh '''
                    echo "⏳ 10초 대기..."
                    sleep 10
                    
                    echo "🔍 컨테이너 상태:"
                    docker-compose -f docker-compose.app.yml ps
                '''
            }
        }
    }

    // ───────────────────────────────────────────────────────────
    // Post Actions
    // ───────────────────────────────────────────────────────────
    post {
        success {
            echo "✅ 빌드 #${BUILD_NUMBER} 배포 성공!"
        }
        failure {
            echo "❌ 빌드 #${BUILD_NUMBER} 배포 실패!"
        }
        always {
            cleanWs()
        }
    }
}
