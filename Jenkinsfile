pipeline {
    agent any
    tools {
        nodejs 'Node.js 20' // 젠킨스 내부 플러그인 도구 사용 복구
    }

    // ───────────────────────────────────────────────────────────
    // 환경 변수 (Jenkins Credentials)
    // ───────────────────────────────────────────────────────────
    environment {
        // Domain
        DOMAIN_NAME = credentials('DOMAIN_NAME')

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
# VITE_API_URL=${DOMAIN_NAME}
EOF

                        echo "📦 [FE] Jenkins 내부에서 npm 설치 및 빌드..."
                        # 권한 이슈 방지를 위해 npm install 이전에 폴더 소유권 보장
                        # CI 환경이므로 npm install 사용
                        npm install --legacy-peer-deps
                        npm run build
                    '''
                }
                echo "✅ [FE] 빌드 완료"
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

# 블록체인 등록 정보
BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS=${BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS}
BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS=${BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS}
BLOCKCHAIN_RPC_URL=${BLOCKCHAIN_RPC_URL}
BLOCKCHAIN_ADMIN_PRIVATE_KEY=${BLOCKCHAIN_ADMIN_PRIVATE_KEY}
EOF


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
