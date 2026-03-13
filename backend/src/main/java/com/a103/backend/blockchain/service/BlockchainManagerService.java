package com.a103.backend.blockchain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.FunctionReturnDecoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthCall;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.tx.RawTransactionManager;
import org.web3j.tx.TransactionManager;
import org.web3j.tx.gas.DefaultGasProvider;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Keys;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.tx.response.PollingTransactionReceiptProcessor;
import org.web3j.abi.EventEncoder;
import org.web3j.abi.datatypes.Event;
import org.web3j.protocol.core.methods.response.Log;
import org.web3j.protocol.core.methods.request.EthFilter;
import org.web3j.protocol.core.methods.response.EthLog;
import com.a103.backend.blockchain.dto.response.TokenStatsResponse;

import jakarta.annotation.PostConstruct;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlockchainManagerService {

    private final Web3j web3j;
    private final Credentials credentials;

    @Value("${blockchain.token-contract-address}")
    private String tokenAddress;

    @Value("${blockchain.platform-contract-address}")
    private String platformAddress;

    @Value("${blockchain.chain-id}")
    private long chainId;

    private TransactionManager txManager;

    @PostConstruct
    public void init() throws Exception {
        // 노드로부터 실제 ChainId를 동적으로 가져와 EIP-155 오류를 완벽히 해결합니다.
        this.chainId = web3j.ethChainId().send().getChainId().longValue();
        
        // 플랫폼 어드민(가스 대납 및 관리자) 트랜잭션 매니저
        this.txManager = new RawTransactionManager(web3j, credentials, chainId);
        
        log.info("🔥 BlockchainManagerService 초기화 완료 (실제 구동 노드 ChainId: {})", chainId);
        log.info("▶️ Platform Contract Address: {}", platformAddress);
        log.info("▶️ Token Contract Address: {}", tokenAddress);
    }

    // ==========================================
    // 공통 유틸리티 메서드: 트랜잭션 전송 및 데이터 읽기
    // ==========================================
    
    /**
     * 상태를 변경하는 트랜잭션을 스마트 컨트랙트로 전송합니다. (관리자 지갑 사용)
     * 이 메서드는 빈번하게 발생하는 '가스 대납(대리 서명)'을 위해 txManager를 사용합니다.
     */
    private String sendAdminTransaction(String contractAddress, Function function) throws Exception {
        return sendTransactionWithCredentials(contractAddress, function, this.txManager);
    }

    /**
     * 유저의 Private Key로 직접 트랜잭션을 발생시킵니다.
     */
    private String sendUserTransaction(String privateKey, String contractAddress, Function function) throws Exception {
        Credentials userCreds = Credentials.create(privateKey);
        RawTransactionManager userManager = new RawTransactionManager(web3j, userCreds, chainId);
        return sendTransactionWithCredentials(contractAddress, function, userManager);
    }

    /**
     * 지정된 TransactionManager를 통해 실제 트랜잭션을 네트워크에 브로드캐스트합니다.
     */
    private String sendTransactionWithCredentials(String contractAddress, Function function, TransactionManager manager) throws Exception {
        String encodedFunction = FunctionEncoder.encode(function);
        
        // 가스 설정 (로컬 하드햇 기준 - 폴리곤 등 에서는 GasProvider를 다르게 짜야합니다)
        BigInteger gasPrice = new DefaultGasProvider().getGasPrice();
        BigInteger gasLimit = new DefaultGasProvider().getGasLimit();

        EthSendTransaction response = manager.sendTransaction(
                gasPrice,
                gasLimit,
                contractAddress,
                encodedFunction,
                BigInteger.ZERO
        );

        if (response.hasError()) {
            throw new RuntimeException(response.getError().getMessage());
        }
        return response.getTransactionHash();
    }

    /**
     * 상태를 변경하지 않고 블록체인에서 데이터를 무료로 읽어옵니다.
     */
    private List<Type<?>> callSmartContract(String contractAddress, Function function) throws Exception {
        String encodedFunction = FunctionEncoder.encode(function);
        Transaction transaction = Transaction.createEthCallTransaction(
                credentials.getAddress(), contractAddress, encodedFunction);

        EthCall response = web3j.ethCall(transaction, DefaultBlockParameterName.LATEST).send();
        
        if (response.hasError()) {
            throw new RuntimeException("EthCall Error: " + response.getError().getMessage());
        }
        
        @SuppressWarnings("unchecked")
        List<Type<?>> decoded = (List<Type<?>>) (List<?>) FunctionReturnDecoder.decode(response.getValue(), function.getOutputParameters());
        return decoded;
    }

    // ==========================================
    // 지갑(Wallet) 및 자격(Role) 관리 메서드
    // ==========================================

    /**
     * 새로운 수탁형 지갑 쌍을 생성합니다. (내부 DB 저장용으로 반환)
     * 가스비(수수료) 대납을 위해 초기 지갑 생성 시 플랫폼 지갑에서 0.05 ETH(MATIC)를 전송해둡니다.
     */
    public String[] createCustodialWallet() throws Exception {
        ECKeyPair keyPair = Keys.createEcKeyPair();
        String privateKey = "0x" + keyPair.getPrivateKey().toString(16);
        String address = "0x" + Keys.getAddress(keyPair);
        
        log.info("새로운 논커스터디얼/내부원장 지갑 생성 완료 (가스비 미충전) - Address: {}", address);
        // 가스비 충전 로직 제거 (플랫폼 어드민 지갑 하나로 모든 트랜잭션 처리)
        
        return new String[]{address, privateKey};
    }

    /**
     * [Write] 생성된 수탁형 지갑에 플랫폼이 역할을 부여합니다. (0:NONE, 1:DONOR, 2:BENEFICIARY, 3:STORE)
     */
    public String assignRole(String address, int roleId) throws Exception {
        log.info("지갑 역할 부여 - 대상: {}, RoleID: {}", address, roleId);
        Function function = new Function(
                "setRole",
                Arrays.asList(new Address(address), new org.web3j.abi.datatypes.generated.Uint8(roleId)), // enum 은 내부적으로 uint8 로 매핑되거나 contract 상에 맞게 uint256으로 변환
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    // ==========================================
    // 1. Write 메서드 (상태 변경, Tx 반환)
    // ==========================================

    /**
     * [Write] FIAT(원화) 결제 완료 후 기부자의 지갑에 토큰 민팅 (플랫폼만 호출 허용)
     */
    public String buyDonationTokenFIAT(String toAddress, BigInteger fiatAmount) throws Exception {
        log.info("FIAT 기반 추가 토큰 발행 - 대상: {}, 금액: {}", toAddress, fiatAmount);
        
        Function function = new Function(
                "buyDonationToken", // 실제 Solidity 스마트 컨트랙트 명
                Arrays.asList(new Address(toAddress), new Uint256(fiatAmount)),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

public static class TxResult {
        public final String txHash;
        public final Long id;
        public TxResult(String txHash, Long id) {
            this.txHash = txHash;
            this.id = id;
        }
    }

    /**
     * [Write/Custodial] 특정 지역으로 보유한 기부금을 배분(기부)
     * 스마트 컨트랙트에서 기부자 본인이 호출해야 하므로, 수탁형 지갑의 Private Key가 필요.
     */
    public TxResult donateToRegion(String donorPrivateKey, long regionId, BigInteger amount) throws Exception {
        log.info("지역 기부(내부원장) - 지역ID: {}, 금액: {}", regionId, amount);

        // KMS/HSM 대신 로컬에서 개인키로부터 주소 추출
        Credentials userCreds = Credentials.create(donorPrivateKey);
        String donorAddress = userCreds.getAddress();

        // 관리자가 가스비를 대신 지불하며 대리 서명
        Function function = new Function(
                "donateToRegion",
                Arrays.asList(
                    new Address(donorAddress),
                    new Uint256(BigInteger.valueOf(regionId)),
                    new Uint256(amount)
                ),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        
        // Wait for receipt to parse the event
        PollingTransactionReceiptProcessor receiptProcessor = new PollingTransactionReceiptProcessor(web3j, 1000, 30);
        TransactionReceipt receipt = receiptProcessor.waitForTransactionReceipt(txHash);
        
        // Parse DonatedToRegion event
        Event event = new Event("DonatedToRegion", 
            Arrays.asList(
                new TypeReference<Uint256>(true) {}, // indexed donationId
                new TypeReference<Address>(true) {}, // indexed donor
                new TypeReference<Uint256>(true) {}, // indexed regionId
                new TypeReference<Uint256>() {}      // amount
            )
        );
        String eventSignatureHash = EventEncoder.encode(event);
        Long donationId = null;

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty()) continue;
            if (logItem.getTopics().get(0).equals(eventSignatureHash)) {
                // donationId is the first indexed parameter (topics.get(1))
                String idHex = logItem.getTopics().get(1);
                // Remove 0x prefix and parse
                donationId = new BigInteger(idHex.substring(2), 16).longValue();
                break;
            }
        }

        return new TxResult(txHash, donationId);
    }

    /**
     * [Write/Custodial] 아동이 지정 상점에서 식사 후, 상점의 매출로 금액을 승인(이전)
     * onlyRole(Role.BENEFICIARY) 제약 조건으로 인해 수혜자 아동의 수탁 지갑으로 서명
     */
    public TxResult authorizeSpend(String beneficiaryPrivateKey, String storeAddress, long regionId, BigInteger amount) throws Exception {
        log.info("사용액 승인(내부원장) - 상점: {}, 지역ID: {}, 금액: {}", storeAddress, regionId, amount);

        // KMS/HSM 대신 로컬에서 개인키로부터 주소 추출
        Credentials userCreds = Credentials.create(beneficiaryPrivateKey);
        String beneficiaryAddress = userCreds.getAddress();

        // 관리자가 가스비를 대신 지불하며 대리 서명
        Function function = new Function(
                "spendAtStore",
                Arrays.asList(
                        new Address(beneficiaryAddress),
                        new Uint256(BigInteger.valueOf(regionId)),
                        new Address(storeAddress),
                        new Uint256(amount)
                ),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        
        // Wait for receipt to parse the event
        PollingTransactionReceiptProcessor receiptProcessor = new PollingTransactionReceiptProcessor(web3j, 1000, 30);
        TransactionReceipt receipt = receiptProcessor.waitForTransactionReceipt(txHash);

        // Parse Spent event
        Event event = new Event("Spent", 
            Arrays.asList(
                new TypeReference<Uint256>(true) {}, // indexed spendId
                new TypeReference<Address>(true) {}, // indexed beneficiary
                new TypeReference<Address>(true) {}, // indexed store
                new TypeReference<Uint256>() {},     // regionId
                new TypeReference<Uint256>() {}      // amount
            )
        );
        String eventSignatureHash = EventEncoder.encode(event);
        Long spendId = null;

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty()) continue;
            if (logItem.getTopics().get(0).equals(eventSignatureHash)) {
                // spendId is the first indexed parameter (topics.get(1))
                String idHex = logItem.getTopics().get(1);
                // Remove 0x prefix and parse
                spendId = new BigInteger(idHex.substring(2), 16).longValue();
                break;
            }
        }

        return new TxResult(txHash, spendId);
    }

    /**
     * [Write] 오프체인 상점 정산 진행 후 누적 토큰을 소각 (플랫폼만 호출 허용)
     */
    public String paySettlement(String settlementId) throws Exception {
        log.info("상점 정산 완료 및 토큰 소각 - 정산 요청 ID: {}", settlementId);
        
        Function function = new Function(
                "paySettlement",
                Collections.singletonList(new Uint256(new BigInteger(settlementId))),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    // ==========================================
    // 2. Read 메서드 (상태 조회, 값 반환)
    // ==========================================

    /**
     * [Read] 특정 사용자(기부자)의 토큰 잔액 조회 (DonationToken 기준)
     */
    public BigInteger getDonorBalance(String donorAddress) throws Exception {
        Function function = new Function(
                "balanceOf",
                Collections.singletonList(new Address(donorAddress)),
                Collections.singletonList(TypeReference.create(Uint256.class))
        );
        
        List<Type<?>> result = callSmartContract(tokenAddress, function);
        if (result.isEmpty()) return BigInteger.ZERO;
        
        return (BigInteger) result.get(0).getValue();
    }

    /**
     * [Read] 특정 상점의 정산 대기(누적) 토큰 액수 조회
     */
    public BigInteger getStoreAccrued(String storeAddress) throws Exception {
        Function function = new Function(
                "storeAccrued",
                Collections.singletonList(new Address(storeAddress)),
                Collections.singletonList(TypeReference.create(Uint256.class))
        );

        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) return BigInteger.ZERO;
        
        return (BigInteger) result.get(0).getValue();
    }

    // ==========================================
    // 추가 Write 메서드 (상태 변경, Tx 반환)
    // ==========================================

    /**
     * [Write] 특정 지역의 기부 풀(Region Pool)을 초기화하고 활성화
     */
    public String setupRegionPool(long regionId, BigInteger minThreshold) throws Exception {
        log.info("지역 풀 초기화 - 지역ID: {}, 최소목표액: {}", regionId, minThreshold);
        Function function = new Function(
                "setupRegionPool",
                Arrays.asList(
                    new Uint256(BigInteger.valueOf(regionId)),
                    new Uint256(minThreshold)
                ),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] 기부 대기 상태 취소 (환불)
     */
    public String cancelRegionDonation(String donorAddress, long donationId) throws Exception {
        log.info("지역 기부 취소 - 기부자: {}, 기부ID: {}", donorAddress, donationId);
        Function function = new Function(
                "cancelRegionDonation",
                Arrays.asList(
                    new Address(donorAddress),
                    new Uint256(BigInteger.valueOf(donationId))
                ),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] 기부금 확정 (지역 풀 잔액에 추가)
     */
    public String confirmRegionDonation(long donationId) throws Exception {
        log.info("지역 기부 확정 - 기부ID: {}", donationId);
        Function function = new Function(
                "confirmRegionDonation",
                Collections.singletonList(new Uint256(BigInteger.valueOf(donationId))),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] 결제 취소
     */
    public String cancelSpend(String callerAddress, long spendId) throws Exception {
        log.info("결제 취소 - 요청자: {}, 결제ID: {}", callerAddress, spendId);
        Function function = new Function(
                "cancelSpend",
                Arrays.asList(
                    new Address(callerAddress),
                    new Uint256(BigInteger.valueOf(spendId))
                ),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] 지역 모금액 분배 (N/1)
     */
    public String processRegion(long regionId, List<String> beneficiaries, BigInteger expiresAt) throws Exception {
        log.info("지역 모금액 분배 - 지역ID: {}, 수혜자 수: {}", regionId, beneficiaries.size());
        
        List<Address> addressList = beneficiaries.stream()
            .map(Address::new)
            .toList();
            
        Function function = new Function(
                "processRegion",
                Arrays.asList(
                    new Uint256(BigInteger.valueOf(regionId)),
                    new org.web3j.abi.datatypes.DynamicArray<>(Address.class, addressList),
                    new Uint256(expiresAt)
                ),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] 상점 환급(정산) 요청
     */
    public TxResult requestSettlement(String storeAddress, BigInteger amount) throws Exception {   
        log.info("상점 정산 요청 - 상점: {}, 금액: {}", storeAddress, amount);
        Function function = new Function(
                "requestSettlement",
                Arrays.asList(
                    new Address(storeAddress),
                    new Uint256(amount)
                ),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        
        // Wait for receipt to parse the event
        PollingTransactionReceiptProcessor receiptProcessor = new PollingTransactionReceiptProcessor(web3j, 1000, 30);
        TransactionReceipt receipt = receiptProcessor.waitForTransactionReceipt(txHash);

        // Parse SettlementRequested event
        Event event = new Event("SettlementRequested", 
            Arrays.asList(
                new TypeReference<Uint256>(true) {}, // indexed settlementId
                new TypeReference<Address>(true) {}, // indexed store
                new TypeReference<Uint256>() {}      // amount
            )
        );
        String eventSignatureHash = EventEncoder.encode(event);
        Long settlementId = null;

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty()) continue;
            if (logItem.getTopics().get(0).equals(eventSignatureHash)) {
                // settlementId is the first indexed parameter (topics.get(1))
                String idHex = logItem.getTopics().get(1);
                // Remove 0x prefix and parse
                settlementId = new BigInteger(idHex.substring(2), 16).longValue();
                break;
            }
        }

        return new TxResult(txHash, settlementId);
    }

    /**
     * [Write] 상점 환급(정산) 승인
     */
    public String approveSettlement(long settlementId) throws Exception {
        log.info("상점 정산 승인 - 정산ID: {}", settlementId);
        Function function = new Function(
                "approveSettlement",
                Collections.singletonList(new Uint256(BigInteger.valueOf(settlementId))),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    // ==========================================
    // 추가 Read 메서드 (상태 조회, 값 반환)
    // ==========================================

    /**
     * [Read] 수혜자의 사용 가능 토큰 잔액(할당량) 조회
     */
    public BigInteger getAllocationAvailable(long regionId, String beneficiaryAddress) throws Exception {
        Function function = new Function(
                "allocations",
                Arrays.asList(
                    new Uint256(BigInteger.valueOf(regionId)),
                    new Address(beneficiaryAddress)
                ),
                Arrays.asList(
                    TypeReference.create(Uint256.class),                         // totalAllocated
                    TypeReference.create(Uint256.class),                         // spent
                    TypeReference.create(Uint256.class),                         // expiresAt
                    new TypeReference<org.web3j.abi.datatypes.Bool>() {}     // exists
                )
        );
        
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) return BigInteger.ZERO;
        
        BigInteger totalAllocated = (BigInteger) result.get(0).getValue();
        BigInteger spent = (BigInteger) result.get(1).getValue();
        BigInteger expiresAt = (BigInteger) result.get(2).getValue();
        boolean exists = (Boolean) result.get(3).getValue();
        
        if (!exists) return BigInteger.ZERO;
        
        return totalAllocated.subtract(spent);
    }

    /**
     * [Read] 지역 풀의 현재 잔액 조회
     */
    public BigInteger getRegionPoolBalance(long regionId) throws Exception {
        Function function = new Function(
                "regionPools",
                Collections.singletonList(new Uint256(BigInteger.valueOf(regionId))),
                Arrays.asList(
                    TypeReference.create(Uint256.class), // minThreshold
                    TypeReference.create(Uint256.class), // currentBalance
                    TypeReference.create(Uint256.class), // carryOverBalance
                    new TypeReference<org.web3j.abi.datatypes.Bool>() {} // active
                )
        );
        
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) return BigInteger.ZERO;
        
        BigInteger currentBalance = (BigInteger) result.get(1).getValue();
        BigInteger carryOverBalance = (BigInteger) result.get(2).getValue();

        return currentBalance.add(carryOverBalance);
    }

    /**
     * [Read] 토큰 발급량 (Total Minted) 및 소각량 (Total Burned), 현재 유통량 조회
     */
    public TokenStatsResponse getTokenStats() throws Exception {
        // 1. 전체 토큰 발급량 (Transfer from address(0))
        EthFilter mintFilter = new EthFilter(DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, tokenAddress);
        Event transferEvent = new Event("Transfer", Arrays.asList(
                new TypeReference<Address>(true) {}, // from
                new TypeReference<Address>(true) {}, // to
                new TypeReference<Uint256>() {}      // value
        ));
        String transferSignature = EventEncoder.encode(transferEvent);
        String zeroTopic = "0x0000000000000000000000000000000000000000000000000000000000000000";
        mintFilter.addSingleTopic(transferSignature);
        mintFilter.addSingleTopic(zeroTopic); // topic1 = from = 0x0

        BigInteger totalMinted = BigInteger.ZERO;
        List<EthLog.LogResult> mintLogs = web3j.ethGetLogs(mintFilter).send().getLogs();
        for (EthLog.LogResult logResult : mintLogs) {
            Log logItem = (Log) logResult.get();
            String data = logItem.getData();
            if (data != null && data.length() >= 66) {
                totalMinted = totalMinted.add(new BigInteger(data.substring(2), 16));
            }
        }

        // 2. 환급되어서 소각된 토큰량 (Transfer to address(0))
        EthFilter burnFilter = new EthFilter(DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, tokenAddress);
        burnFilter.addSingleTopic(transferSignature);
        burnFilter.addNullTopic(); // ignore topic1
        burnFilter.addSingleTopic(zeroTopic); // topic2 = to = 0x0

        BigInteger totalBurned = BigInteger.ZERO;
        List<EthLog.LogResult> burnLogs = web3j.ethGetLogs(burnFilter).send().getLogs();
        for (EthLog.LogResult logResult : burnLogs) {
            Log logItem = (Log) logResult.get();
            String data = logItem.getData();
            if (data != null && data.length() >= 66) {
                totalBurned = totalBurned.add(new BigInteger(data.substring(2), 16));
            }
        }

        // 3. 현재 유통량 (totalSupply)
        Function supplyFunc = new Function("totalSupply", Collections.emptyList(), Arrays.asList(new TypeReference<Uint256>() {}));
        String currentSupply = "0";
        try {
            List<Type<?>> res = callSmartContract(tokenAddress, supplyFunc);
            if (!res.isEmpty()) {
                currentSupply = res.get(0).getValue().toString();
            }
        } catch (Exception e) {
            log.error("Failed to query totalSupply", e);
        }

        return new TokenStatsResponse(totalMinted.toString(), totalBurned.toString(), currentSupply);
    }
}