import hre from "hardhat";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

async function main() {
  const networkName = hre.network.name;
  const [deployer] = await hre.ethers.getSigners();
  console.log('Network:', networkName);
  console.log('Deployer:', deployer.address);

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

  const chainId = Number(hre.network.config.chainId ?? 0);

  writeDeploymentArtifact({
    network: networkName,
    chainId,
    deployer: deployer.address,
    tokenAddress,
    platformAddress,
  });

  syncBackendEnv({ networkName, chainId, tokenAddress, platformAddress });
  syncFrontendEnv({ networkName, tokenAddress, platformAddress });

  console.log(`🔑 TOKEN:    ${tokenAddress}`);
  console.log(`🔑 PLATFORM: ${platformAddress}`);
}

function getProjectRoot() {
  const isDocker = fs.existsSync('/project');
  return isDocker ? '/project' : path.join(__dirname, '../..');
}

function getBackendEnvPath(projectRoot) {
  const configured = process.env.BACKEND_ENV_PATH?.trim();
  if (!configured) {
    return path.join(projectRoot, 'backend/.env');
  }
  return path.isAbsolute(configured) ? configured : path.resolve(path.join(projectRoot, 'blockchain'), configured);
}

function getFrontendEnvPath(projectRoot) {
  const configured = process.env.FRONTEND_ENV_PATH?.trim();
  if (!configured) {
    return path.join(projectRoot, 'frontend/.env');
  }
  return path.isAbsolute(configured) ? configured : path.resolve(path.join(projectRoot, 'blockchain'), configured);
}

function getNetworkRpcUrl(networkName) {
  if (networkName === 'hardhat' || networkName === 'localhost') {
    return 'http://localhost:8545';
  }
  if (networkName === 'sepolia') {
    return process.env.SEPOLIA_RPC_URL || 'RPC_URL_IS_MISSING';
  }
  return process.env.SEPOLIA_RPC_URL || 'RPC_URL_IS_MISSING';
}

function getExplorerUrl(networkName) {
  if (networkName === 'sepolia') {
    return 'https://sepolia.etherscan.io';
  }
  if (networkName === 'hardhat' || networkName === 'localhost') {
    return 'http://localhost:8545';
  }
  return 'https://etherscan.io';
}

function syncBackendEnv({ networkName, chainId, tokenAddress, platformAddress }) {
  const projectRoot = getProjectRoot();
  const backendEnvPath = getBackendEnvPath(projectRoot);

  const adminKey =
    networkName === 'hardhat' || networkName === 'localhost'
      ? '0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80'
      : (process.env.DEPLOYER_PRIVATE_KEY || 'PRIVATE_KEY_IS_MISSING');

  updateEnvFile(backendEnvPath, {
    BLOCKCHAIN_RPC_URL: getNetworkRpcUrl(networkName),
    BLOCKCHAIN_ADMIN_PRIVATE_KEY: adminKey,
    BLOCKCHAIN_TOKEN_CONTRACT_ADDRESS: tokenAddress,
    BLOCKCHAIN_PLATFORM_CONTRACT_ADDRESS: platformAddress,
    BLOCKCHAIN_CHAIN_ID: String(chainId || 31337),
  });
  console.log(`✅ Backend .env 업데이트 완료 [${networkName}]: ${backendEnvPath}`);
}

function syncFrontendEnv({ networkName, tokenAddress, platformAddress }) {
  const projectRoot = getProjectRoot();
  const frontendEnvPath = getFrontendEnvPath(projectRoot);

  updateEnvFile(frontendEnvPath, {
    VITE_CONTRACT_ADDRESS: platformAddress,
    VITE_TOKEN_ADDRESS: tokenAddress,
    VITE_WEB3_RPC_URL: getNetworkRpcUrl(networkName),
    VITE_EXPLORER_URL: getExplorerUrl(networkName),
  });
  console.log(`✅ Frontend .env 업데이트 완료 [${networkName}]: ${frontendEnvPath}`);
}

function writeDeploymentArtifact({ network, chainId, deployer, tokenAddress, platformAddress }) {
  const outputDir = path.join(__dirname, '../deployments');
  const outputPath = path.join(outputDir, `${network}.json`);

  if (!fs.existsSync(outputDir)) {
    fs.mkdirSync(outputDir, { recursive: true });
  }

  const payload = {
    network,
    chainId,
    deployedAt: new Date().toISOString(),
    deployer,
    contracts: {
      donationToken: tokenAddress,
      donationPlatform: platformAddress,
    },
  };

  fs.writeFileSync(outputPath, JSON.stringify(payload, null, 2));
  console.log(`✅ Deployment artifact 저장: ${outputPath}`);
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
