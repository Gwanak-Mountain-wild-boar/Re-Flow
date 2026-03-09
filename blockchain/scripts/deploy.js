const hre = require("hardhat");
const fs = require("fs");
const path = require("path");

async function main() {
  const [deployer] = await hre.ethers.getSigners();
  console.log('Deploying contracts with account:', deployer.address);

  const DonationToken = await hre.ethers.getContractFactory('DonationToken');
  const instance = await DonationToken.deploy();
  await instance.deployed();

  console.log('DonationToken deployed to:', instance.address);

  // Frontend .env 파일 경로 설정
  const envFilePath = path.join(__dirname, "../../Frontend/.env");

  let envContent = "";
  if (fs.existsSync(envFilePath)) {
    envContent = fs.readFileSync(envFilePath, "utf8");
  }

  // VITE_CONTRACT_ADDRESS 업데이트 또는 추가
  const regex = /^VITE_CONTRACT_ADDRESS=.*$/m;
  if (envContent.match(regex)) {
    envContent = envContent.replace(
      regex,
      `VITE_CONTRACT_ADDRESS=${instance.address}`
    );
  } else {
    envContent += `\nVITE_CONTRACT_ADDRESS=${instance.address}\n`;
  }

  // 파일 저장
  fs.writeFileSync(envFilePath, envContent.trim() + "\n");
  console.log(`✅ Frontend .env 파일에 컨트랙트 주소가 자동 업데이트 되었습니다: ${instance.address}`);
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
