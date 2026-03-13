const hre = require("hardhat");
const fs = require("fs");
const path = require("path");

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

  // Frontend .env 파일 업데이트 (VITE_...)
  const frontendEnvPath = path.join(__dirname, "../../frontend/.env");
  updateEnvFile(frontendEnvPath, {
    "VITE_CONTRACT_ADDRESS": platformAddress,
    "VITE_TOKEN_ADDRESS": tokenAddress
  });
  console.log(`✅ Frontend .env 업데이트 완료: ${frontendEnvPath}`);

  // Backend .env 파일 업데이트 (BLOCKCHAIN_...)
  const backendEnvPath = path.join(__dirname, "../../backend/.env");
  
  // 기본적으로 하드햇 로컬 체인 정보를 연결하지만, 
  // 실제 배포 시에는 사용하는 네트워크에 맞게 변경될 수 있어야 합니다.
  updateEnvFile(backendEnvPath, {
    "BLOCKCHAIN_RPC_URL": "http://127.0.0.1:8545",
    "BLOCKCHAIN_ADMIN_PRIVATE_KEY": "0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80", // Hardhat account 0
    "BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS": tokenAddress,
    "BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS": platformAddress,
    "BLOCKCHAIN_CHAIN_ID": "31337"
  });
  console.log(`✅ Backend .env 구성/업데이트 완료: ${backendEnvPath}`);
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
