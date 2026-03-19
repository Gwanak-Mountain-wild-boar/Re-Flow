import hre from "hardhat";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

async function main() {
  const [deployer] = await hre.ethers.getSigners();
  console.log('Deploying contracts with account:', deployer.address);

  // 1. DonationToken 배포
  console.log("Deploying DonationToken...");
  const DonationToken = await hre.ethers.getContractFactory('DonationToken');
  const tokenInstance = await DonationToken.deploy();
  await tokenInstance.deployed();
  const tokenAddress = tokenInstance.address;
  console.log('DonationToken deployed to:', tokenAddress);

  // 2. DonationPlatform 배포 (DonationToken 주소 주입)
  console.log("Deploying DonationPlatform...");
  const DonationPlatform = await hre.ethers.getContractFactory('DonationPlatform');
  const platformInstance = await DonationPlatform.deploy(tokenAddress);
  await platformInstance.deployed();
  const platformAddress = platformInstance.address;
  console.log('DonationPlatform deployed to:', platformAddress);

  // 3. DonationToken의 소유권을 플랫폼 컨트랙트로 이전 (플랫폼이 mint/burn 할 수 있도록)
  console.log('Transferring DonationToken ownership to DonationPlatform...');
  const transferTx = await tokenInstance.transferOwnership(platformAddress);
  await transferTx.wait();
  console.log('Ownership transferred successfully!');

  // =====================================
  // 환경변수 업데이트 (.env 파일 생성 및 수정)
  // =====================================

  // Docker 컨테이너 내부에서는 /project(볼륨 마운트), 로컬에서는 상대경로 사용
  const isDocker = fs.existsSync('/project');
  const projectRoot = isDocker ? '/project' : path.join(__dirname, '../..');

  // Frontend .env 파일 업데이트 (VITE_...)
  const frontendEnvPath = path.join(projectRoot, "frontend/.env");
  updateEnvFile(frontendEnvPath, {
    "VITE_CONTRACT_ADDRESS": platformAddress,
    "VITE_TOKEN_ADDRESS": tokenAddress
  });
  console.log(`✅ Frontend .env 업데이트 완료: ${frontendEnvPath}`);

  // Backend .env 파일 업데이트 (BLOCKCHAIN_...)
  const backendEnvPath = path.join(projectRoot, "backend/.env");
  
  // 현재 실행된 네트워크 파악 (ex: 'hardhat', 'localhost', 'mumbai', 'sepolia' 등)
  const networkName = hre.network.name;
  
  let rpcUrl, adminKey, chainId;

  if (networkName === "hardhat" || networkName === "localhost") {
    // backend/.env는 항상 localhost로 저장 (로컬 개발 기준)
    // Docker 배포 환경에서는 docker-compose.app.yml이 BLOCKCHAIN_RPC_URL을 hardhat_node:8545로 오버라이드
    rpcUrl = "http://localhost:8545";
    adminKey = "0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80"; // 하드햇 0번 계정
    chainId = "31337";
  } else {
    // 테스트넷 또는 메인넷 환경 (.env 파일이나 환경 변수에서 동적으로 주입받음)
    rpcUrl = process.env.MUMBAI_RPC_URL || process.env.SEPOLIA_RPC_URL || "RPC_URL_IS_MISSING";
    adminKey = process.env.DEPLOYER_PRIVATE_KEY || "PRIVATE_KEY_IS_MISSING";
    chainId = hre.network.config.chainId.toString();
  }

  updateEnvFile(backendEnvPath, {
    "BLOCKCHAIN_RPC_URL": rpcUrl,
    "BLOCKCHAIN_ADMIN_PRIVATE_KEY": adminKey,
    "BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS": tokenAddress,
    "BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS": platformAddress,
    "BLOCKCHAIN_CHAIN_ID": chainId
  });
  console.log(`✅ Backend .env 구성/업데이트 완료 [Network: ${networkName}]: ${backendEnvPath}`);
  console.log(`🔑 TOKEN:    ${tokenAddress}`);
  console.log(`🔑 PLATFORM: ${platformAddress}`);
}

// 환경변수(.env) 파일을 읽어서 새로운 키-값으로 업데이트하거나 추가하는 유틸리티 함수
function updateEnvFile(filePath, newValues) {
  let envContent = "";
  if (fs.existsSync(filePath)) {
    envContent = fs.readFileSync(filePath, "utf8");
  }

  for (const [key, value] of Object.entries(newValues)) {
    const regex = new RegExp(`^${key}=.*$`, "m");
    if (envContent.match(regex)) {
      envContent = envContent.replace(regex, `${key}=${value}`);
    } else {
      if (envContent.length > 0 && !envContent.endsWith('\n')) {
        envContent += '\n';
      }
      envContent += `${key}=${value}\n`;
    }
  }

  envContent = envContent.replace(/\n{3,}/g, '\n\n').trim() + "\n";
  
  const dir = path.dirname(filePath);
  if (!fs.existsSync(dir)) {
    fs.mkdirSync(dir, { recursive: true });
  }

  fs.writeFileSync(filePath, envContent);
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
