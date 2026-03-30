package com.a103.backend.blockchain.service;

import com.a103.backend.blockchain.dto.response.*;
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
import org.web3j.abi.datatypes.generated.Uint8;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthCall;
import org.web3j.protocol.core.methods.response.EthEstimateGas;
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

import jakarta.annotation.PostConstruct;
import java.math.BigInteger;
import java.util.*;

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

    private final String configuredGasPrice = "1000000000";

    private final String configuredGasLimit = "300000";

    private TransactionManager txManager;

    @PostConstruct
    public void init() throws Exception {
        this.chainId = web3j.ethChainId().send().getChainId().longValue();
        this.txManager = new RawTransactionManager(web3j, credentials, chainId);
        log.info("BlockchainManagerService 초기화 완료 (ChainId: {})", chainId);
        log.info("Platform Contract: {}", platformAddress);
        log.info("Token Contract: {}", tokenAddress);
    }



    // ==========================================
    // 공통 유틸리티 메서드
    // ==========================================

    private String sendAdminTransaction(String contractAddress, Function function) throws Exception {
        return sendTransactionWithCredentials(contractAddress, function, this.txManager);
    }

    /**
     * 지정된 TransactionManager를 통해 실제 트랜잭션을 네트워크에 브로드캐스트합니다.
     */
    private String sendTransactionWithCredentials(String contractAddress, Function function, TransactionManager manager) throws Exception {
        String encodedFunction = FunctionEncoder.encode(function);
    
        // 1. Gas Price 동적 조회 (고정값 대신 네트워크 시세 반영)
        BigInteger gasPrice = web3j.ethGasPrice().send().getGasPrice();
        // 네트워크 상황에 따라 1.1배 정도 높여주면 'underpriced' 에러를 방지할 수 있습니다.
        gasPrice = gasPrice.multiply(BigInteger.valueOf(11)).divide(BigInteger.valueOf(10));
        
        // 1) Gas price: try network suggestion, add small buffer to avoid 'replacement underpriced'
        try {
            gasPrice = web3j.ethGasPrice().send().getGasPrice();
            gasPrice = gasPrice.multiply(BigInteger.valueOf(11)).divide(BigInteger.valueOf(10)); // *1.1
        } catch (Exception e) {
            try {
                gasPrice = new BigInteger(configuredGasPrice);
            } catch (Exception ex) {
                gasPrice = new DefaultGasProvider().getGasPrice();
            }
        }

        // 2) Gas limit: estimate then add safety margin
        BigInteger gasLimit;
        try {
            Transaction ethCallTx = Transaction.createEthCallTransaction(
                    credentials.getAddress(), contractAddress, encodedFunction);
            EthEstimateGas estimate = web3j.ethEstimateGas(ethCallTx).send();
            if (estimate.hasError() || estimate.getAmountUsed() == null) {
                gasLimit = new BigInteger(configuredGasLimit);
            } else {
                gasLimit = estimate.getAmountUsed().multiply(BigInteger.valueOf(12)).divide(BigInteger.valueOf(10)); // *1.2
            }
        } catch (Exception e) {
            try {
                gasLimit = new BigInteger(configuredGasLimit);
            } catch (Exception ex) {
                gasLimit = new DefaultGasProvider().getGasLimit();
            }
        }

        log.info("Sending tx with gasPrice={} wei, gasLimit={}", gasPrice, gasLimit);

        EthSendTransaction response = manager.sendTransaction(gasPrice, gasLimit, contractAddress, encodedFunction, BigInteger.ZERO);
        if (response.hasError()) {
            throw new RuntimeException("RPC Error: " + response.getError().getMessage());
        }

        String txHash = response.getTransactionHash();
        // Wait for inclusion to avoid queued-cost accumulation
        waitForReceipt(txHash);
        return txHash;
    }

    private List<Type<?>> callSmartContract(String contractAddress, Function function) throws Exception {
        String encodedFunction = FunctionEncoder.encode(function);
        Transaction transaction = Transaction.createEthCallTransaction(credentials.getAddress(), contractAddress, encodedFunction);
        EthCall response = web3j.ethCall(transaction, DefaultBlockParameterName.LATEST).send();
        if (response.hasError()) {
            throw new RuntimeException("EthCall Error: " + response.getError().getMessage());
        }
        @SuppressWarnings("unchecked")
        List<Type<?>> decoded = (List<Type<?>>) (List<?>) FunctionReturnDecoder.decode(response.getValue(), function.getOutputParameters());
        return decoded;
    }

    // ==========================================
    // 지갑(Wallet) 및 역할(Role) 관리
    // ==========================================

    public String[] createCustodialWallet() throws Exception {
        ECKeyPair keyPair = Keys.createEcKeyPair();
        String privateKey = "0x" + keyPair.getPrivateKey().toString(16);
        String address = "0x" + Keys.getAddress(keyPair);
        log.info("수탁형 지갑 생성 완료 - Address: {}", address);
        return new String[]{address, privateKey};
    }

    /**
     * [Write] setRole(address account, Role role) - 지갑에 역할 부여
     */
    public String assignRole(String account, int role) throws Exception {
        log.info("지갑 역할 부여 - account: {}, role: {}", account, role);
        Function function = new Function(
                "setRole",
                Arrays.asList(new Address(account), new Uint8(role)),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    // ==========================================
    // Write 메서드 (상태 변경)
    // ==========================================

    /**
     * [Write] refundDonorToken(address donor, uint256 amount) - 기부자 토큰 소각 (원화 환불 처리)
     * 백엔드에서 오프체인 원화 환불 후 호출하여 온체인 토큰을 소각합니다.
     */
    public BlockchainTxResponse refundDonorToken(String donor, BigInteger amount) throws Exception {
        log.info("기부자 토큰 환불 소각 - donor: {}, amount: {}", donor, amount);
        Function function = new Function(
                "refundDonorToken",
                Arrays.asList(new Address(donor), new Uint256(amount)),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        waitForReceipt(txHash);
        return BlockchainTxResponse.success(txHash);
    }

    /**
     * [Write] buyDonationToken(address donor, uint256 amount) - 토큰 발급
     * DonationTokenPurchased 이벤트에서 donor, coinAmount, tokenAmount 파싱
     */
    public MintTokenResponse buyDonationToken(String donor, BigInteger amount) throws Exception {
        log.info("토큰 민팅 - donor: {}, amount: {}", donor, amount);
        Function function = new Function(
                "buyDonationToken",
                Arrays.asList(new Address(donor), new Uint256(amount)),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("DonationTokenPurchased", Arrays.asList(
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>() {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            String donorAddr = "0x" + logItem.getTopics().get(1).substring(26);
            String data = logItem.getData();
            long coinAmount = dataWord(data, 0).longValue();
            long tokenAmount = dataWord(data, 1).longValue();
            return MintTokenResponse.success(txHash, donorAddr, coinAmount, tokenAmount);
        }
        return MintTokenResponse.success(txHash, donor, 0L, amount.longValue());
    }

    /**
     * [Write] donateToRegion(address donor, uint256 regionId, uint256 amount) - 지역 기부
     * DonatedToRegion 이벤트에서 donationId 파싱
     */
    public DonateTxResponse donateToRegion(String donorAddress, long regionId, BigInteger amount) throws Exception {
        log.info("지역 기부 - donor: {}, regionId: {}, amount: {}", donorAddress, regionId, amount);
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
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("DonatedToRegion", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long donationId = topicToLong(logItem.getTopics().get(1));
            return DonateTxResponse.success(txHash, donationId, donorAddress, regionId, amount.longValue());
        }
        return DonateTxResponse.success(txHash, -1L, donorAddress, regionId, amount.longValue());
    }

    /**
     * [Write] spendAtStore(address beneficiary, uint256 regionId, address store, uint256 amount) - 결제
     * Spent 이벤트에서 spendId 파싱
     */
    public SpendTxResponse authorizeSpend(String beneficiaryAddress, long regionId, String storeAddress, BigInteger amount) throws Exception {
        log.info("토큰 결제 - beneficiary: {}, regionId: {}, store: {}, amount: {}",
                beneficiaryAddress, regionId, storeAddress, amount);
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
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("Spent", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>() {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long spendId = topicToLong(logItem.getTopics().get(1));
            return SpendTxResponse.success(txHash, spendId, beneficiaryAddress, storeAddress, regionId, amount.longValue());
        }
        return SpendTxResponse.success(txHash, -1L, beneficiaryAddress, storeAddress, regionId, amount.longValue());
    }

    /**
     * [Write] setupRegionPool(uint256 regionId, uint256 minThreshold) - 지역 풀 초기화
     */
    public String setupRegionPool(long regionId, BigInteger minThreshold) throws Exception {
        log.info("지역 풀 초기화 - regionId: {}, minThreshold: {}", regionId, minThreshold);
        Function function = new Function(
                "setupRegionPool",
                Arrays.asList(new Uint256(BigInteger.valueOf(regionId)), new Uint256(minThreshold)),
                Collections.emptyList()
        );
        return sendAdminTransaction(platformAddress, function);
    }

    /**
     * [Write] cancelRegionDonation(uint256 donationId) - 지역 기부 취소
     * donor를 regionDonations 매핑에서 자동 조회
     * RegionDonationCancelled 이벤트에서 donationId, donor 파싱
     */
    public CancelDonationResponse cancelRegionDonation(long donationId) throws Exception {
        log.info("지역 기부 취소 - donationId: {}", donationId);
        String donor = getRegionDonationDonor(donationId);

        Function function = new Function(
                "cancelRegionDonation",
                Arrays.asList(new Address(donor), new Uint256(BigInteger.valueOf(donationId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("RegionDonationCancelled", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedId = topicToLong(logItem.getTopics().get(1));
            String parsedDonor = "0x" + logItem.getTopics().get(2).substring(26);
            return CancelDonationResponse.success(txHash, parsedId, parsedDonor);
        }
        return CancelDonationResponse.success(txHash, donationId, donor);
    }

    /**
     * [Write] confirmRegionDonation(uint256 donationId) - 지역 기부 확정
     * RegionDonationConfirmed 이벤트에서 donationId, regionId, amount 파싱
     */
    public ConfirmDonationResponse confirmRegionDonation(long donationId) throws Exception {
        log.info("지역 기부 확정 - donationId: {}", donationId);
        Function function = new Function(
                "confirmRegionDonation",
                Collections.singletonList(new Uint256(BigInteger.valueOf(donationId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("RegionDonationConfirmed", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedDonationId = topicToLong(logItem.getTopics().get(1));
            long parsedRegionId = topicToLong(logItem.getTopics().get(2));
            long parsedAmount = dataWord(logItem.getData(), 0).longValue();
            return new ConfirmDonationResponse(parsedDonationId, parsedRegionId, parsedAmount);
        }
        return new ConfirmDonationResponse(donationId, -1L, -1L);
    }

    /**
     * [Write] confirmRegionDonationBatch(uint256[] donationIds) - 지역 기부 일괄 확정
     * PENDING이 아닌 건은 컨트랙트에서 스킵됩니다.
     */
    public BlockchainTxResponse confirmRegionDonationBatch(List<Long> donationIds) throws Exception {
        log.info("지역 기부 일괄 확정 - {} 건", donationIds.size());
        List<Uint256> idList = donationIds.stream()
                .map(id -> new Uint256(BigInteger.valueOf(id)))
                .toList();
        Function function = new Function(
                "confirmRegionDonationBatch",
                Collections.singletonList(new org.web3j.abi.datatypes.DynamicArray<>(Uint256.class, idList)),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        waitForReceipt(txHash);
        return BlockchainTxResponse.success(txHash);
    }

    /**
     * [Write] cancelSpend(uint256 spendId) - 결제 취소
     * 플랫폼 관리자 주소를 caller로 사용
     * SpendCancelled 이벤트에서 spendId, initiator 파싱
     */
    public CancelSpendResponse cancelSpend(long spendId) throws Exception {
        log.info("결제 취소 - spendId: {}", spendId);
        String callerAddress = credentials.getAddress();

        Function function = new Function(
                "cancelSpend",
                Arrays.asList(new Address(callerAddress), new Uint256(BigInteger.valueOf(spendId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("SpendCancelled", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedSpendId = topicToLong(logItem.getTopics().get(1));
            String initiator = "0x" + logItem.getTopics().get(2).substring(26);
            return new CancelSpendResponse(parsedSpendId, initiator);
        }
        return new CancelSpendResponse(spendId, callerAddress);
    }

    /**
     * [Write] collectRegionFunds - 지역 자금 수집·잠금 (1단계)
     * RegionFundsCollected(분배 진행 가능) 또는 RegionCarryOver(이월) 이벤트 파싱
     */
    public CollectRegionResponse collectRegionFunds(long regionId) throws Exception {
        log.info("지역 자금 수집 - regionId: {}", regionId);
        Function function = new Function(
                "collectRegionFunds",
                Collections.singletonList(new Uint256(BigInteger.valueOf(regionId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        // RegionFundsCollected(uint256 indexed regionId, uint256 lockedAmount)
        Event collectedEvent = new Event("RegionFundsCollected", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String collectedSig = EventEncoder.encode(collectedEvent);
        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(collectedSig)) continue;
            long parsedRegionId = topicToLong(logItem.getTopics().get(1));
            long lockedAmount = dataWord(logItem.getData(), 0).longValue();
            return CollectRegionResponse.collected(txHash, parsedRegionId, lockedAmount);
        }

        // RegionCarryOver(uint256 indexed regionId, uint256 totalAmount) - 최소 목표액 미달 이월
        Event carryOverEvent = new Event("RegionCarryOver", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String carryOverSig = EventEncoder.encode(carryOverEvent);
        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(carryOverSig)) continue;
            long parsedRegionId = topicToLong(logItem.getTopics().get(1));
            long carryOverAmount = dataWord(logItem.getData(), 0).longValue();
            return CollectRegionResponse.carriedOver(txHash, parsedRegionId, carryOverAmount);
        }
        return CollectRegionResponse.collected(txHash, regionId, 0L);
    }

    /**
     * [Write] distributeChunk - 수혜자 청크 분배 (2단계, 반복 호출 가능)
     * 백엔드에서 계산한 amountPerPerson을 전달. RegionChunkDistributed 이벤트 파싱
     */
    public DistributeChunkResponse distributeChunk(long regionId, List<String> beneficiaries,
                                                   BigInteger amountPerPerson) throws Exception {
        log.info("청크 분배 - regionId: {}, 수혜자 수: {}, amountPerPerson: {}", regionId, beneficiaries.size(), amountPerPerson);
        List<Address> addressList = beneficiaries.stream().map(Address::new).toList();
        Function function = new Function(
                "distributeChunk",
                Arrays.asList(
                        new Uint256(BigInteger.valueOf(regionId)),
                        new org.web3j.abi.datatypes.DynamicArray<>(Address.class, addressList),
                        new Uint256(amountPerPerson)
                ),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("RegionChunkDistributed", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);
        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedRegionId = topicToLong(logItem.getTopics().get(1));
            long count = dataWord(logItem.getData(), 0).longValue();
            long parsedAmount = dataWord(logItem.getData(), 1).longValue();
            return new DistributeChunkResponse(txHash, parsedRegionId, count, parsedAmount);
        }
        return new DistributeChunkResponse(txHash, regionId, beneficiaries.size(), amountPerPerson.longValue());
    }

    /**
     * [Write] finalizeDistribution - 분배 완료 처리 (3단계)
     * 짜투리 잔액 이월 후 RegionDistributed 이벤트에서 최종 요약 파싱
     */
    public ProcessRegionResponse finalizeDistribution(long regionId) throws Exception {
        log.info("분배 완료 처리 - regionId: {}", regionId);
        Function function = new Function(
                "finalizeDistribution",
                Collections.singletonList(new Uint256(BigInteger.valueOf(regionId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("RegionDistributed", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {},
                new TypeReference<Uint256>() {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);
        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedRegionId = topicToLong(logItem.getTopics().get(1));
            String data = logItem.getData();
            long totalAmount = dataWord(data, 0).longValue();
            long perPerson = dataWord(data, 1).longValue();
            long leftoverAmount = dataWord(data, 2).longValue();
            return new ProcessRegionResponse(new ProcessRegionResponse.Events(
                    new ProcessRegionResponse.RegionDistributedEvent(parsedRegionId, totalAmount, perPerson, leftoverAmount)));
        }
        return new ProcessRegionResponse(null);
    }

    /**
     * [Write] requestSettlement(address store, uint256 amount) - 상점 정산 요청
     * SettlementRequested 이벤트에서 settlementId, merchant, amount 파싱
     */
    public RequestSettlementResponse requestSettlement(String merchantAddress, BigInteger amount) throws Exception {
        log.info("상점 정산 요청 - merchant: {}, amount: {}", merchantAddress, amount);
        Function function = new Function(
                "requestSettlement",
                Arrays.asList(new Address(merchantAddress), new Uint256(amount)),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("SettlementRequested", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long settlementId = topicToLong(logItem.getTopics().get(1));
            String merchant = "0x" + logItem.getTopics().get(2).substring(26);
            long parsedAmount = dataWord(logItem.getData(), 0).longValue();
            return new RequestSettlementResponse(settlementId, merchant, parsedAmount);
        }
        return new RequestSettlementResponse(-1L, merchantAddress, amount.longValue());
    }

    /**
     * [Write] approveSettlement(uint256 settlementId) - 정산 승인
     * 승인 후 settlements 매핑에서 merchant, totalAmount 조회
     */
    public SettlementTxResponse approveSettlement(long settlementId) throws Exception {
        log.info("정산 승인 - settlementId: {}", settlementId);
        Function function = new Function(
                "approveSettlement",
                Collections.singletonList(new Uint256(BigInteger.valueOf(settlementId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        return readSettlementDetails(settlementId, txHash);
    }

    /**
     * [Write] paySettlement(uint256 settlementId) - 토큰 현금화 소각 처리
     * SettlementPaid 이벤트에서 settlementId, merchant, totalAmount 파싱
     */
    public SettlementTxResponse paySettlement(long settlementId) throws Exception {
        log.info("정산 소각 처리 - settlementId: {}", settlementId);
        Function function = new Function(
                "paySettlement",
                Collections.singletonList(new Uint256(BigInteger.valueOf(settlementId))),
                Collections.emptyList()
        );
        String txHash = sendAdminTransaction(platformAddress, function);
        TransactionReceipt receipt = waitForReceipt(txHash);

        Event event = new Event("SettlementPaid", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String eventSig = EventEncoder.encode(event);

        for (Log logItem : receipt.getLogs()) {
            if (logItem.getTopics().isEmpty() || !logItem.getTopics().get(0).equals(eventSig)) continue;
            long parsedId = topicToLong(logItem.getTopics().get(1));
            String merchant = "0x" + logItem.getTopics().get(2).substring(26);
            long totalAmount = dataWord(logItem.getData(), 0).longValue();
            return new SettlementTxResponse(parsedId, merchant, totalAmount, txHash);
        }
        return readSettlementDetails(settlementId, txHash);
    }

    // ==========================================
    // Read 메서드 (상태 조회)
    // ==========================================

    /**
     * [Read] balanceOf(address account) - 기부자 토큰 잔액 조회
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
     * [Read] storeAccrued(address merchant) - 상점 보유 토큰 조회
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

    /**
     * [Read] allocations(uint256 regionId, address beneficiary) - 수혜자 토큰 배분 조회
     */
    public AllocationResponse getAllocation(long regionId, String beneficiaryAddress) throws Exception {
        Function function = new Function(
                "allocations",
                Arrays.asList(new Uint256(BigInteger.valueOf(regionId)), new Address(beneficiaryAddress)),
                Arrays.asList(
                        TypeReference.create(Uint256.class),
                        TypeReference.create(Uint256.class),
                        new TypeReference<org.web3j.abi.datatypes.Bool>() {}
                )
        );
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) return new AllocationResponse(0L, 0L, 0L, false);

        long totalAllocated = ((BigInteger) result.get(0).getValue()).longValue();
        long spent = ((BigInteger) result.get(1).getValue()).longValue();
        boolean exists = (Boolean) result.get(2).getValue();
        long available = totalAllocated - spent;
        return new AllocationResponse(totalAllocated, spent, available, exists);
    }

    /**
     * [Read] regionPools(uint256 regionId) - 지역 풀 현황 조회
     */
    public RegionPoolResponse getRegionPool(long regionId) throws Exception {
        Function function = new Function(
                "regionPools",
                Collections.singletonList(new Uint256(BigInteger.valueOf(regionId))),
                Arrays.asList(
                        TypeReference.create(Uint256.class),
                        TypeReference.create(Uint256.class),
                        TypeReference.create(Uint256.class),
                        new TypeReference<org.web3j.abi.datatypes.Bool>() {}
                )
        );
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) return new RegionPoolResponse(0L, 0L, 0L, 0L, false);

        long minThreshold = ((BigInteger) result.get(0).getValue()).longValue();
        long currentBalance = ((BigInteger) result.get(1).getValue()).longValue();
        long carryOverBalance = ((BigInteger) result.get(2).getValue()).longValue();
        boolean active = (Boolean) result.get(3).getValue();
        long pendingAmount = computePendingDonations(regionId).longValue();
        return new RegionPoolResponse(minThreshold, currentBalance, carryOverBalance, pendingAmount, active);
    }

    /**
     * [Read] 토큰 발급/소각 통계 조회
     */
    public TokenStatsResponse getTokenStats() throws Exception {
        EthFilter mintFilter = new EthFilter(DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, tokenAddress);
        Event transferEvent = new Event("Transfer", Arrays.asList(
                new TypeReference<Address>(true) {}, new TypeReference<Address>(true) {}, new TypeReference<Uint256>() {}
        ));
        String transferSig = EventEncoder.encode(transferEvent);
        String zeroTopic = "0x0000000000000000000000000000000000000000000000000000000000000000";
        mintFilter.addSingleTopic(transferSig);
        mintFilter.addSingleTopic(zeroTopic);

        BigInteger totalMinted = BigInteger.ZERO;
        for (EthLog.LogResult<?> logResult : web3j.ethGetLogs(mintFilter).send().getLogs()) {
            Log logItem = (Log) logResult.get();
            String data = logItem.getData();
            if (data != null && data.length() >= 66) {
                totalMinted = totalMinted.add(new BigInteger(data.substring(2), 16));
            }
        }

        EthFilter burnFilter = new EthFilter(DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, tokenAddress);
        burnFilter.addSingleTopic(transferSig);
        burnFilter.addNullTopic();
        burnFilter.addSingleTopic(zeroTopic);

        BigInteger totalBurned = BigInteger.ZERO;
        for (EthLog.LogResult<?> logResult : web3j.ethGetLogs(burnFilter).send().getLogs()) {
            Log logItem = (Log) logResult.get();
            String data = logItem.getData();
            if (data != null && data.length() >= 66) {
                totalBurned = totalBurned.add(new BigInteger(data.substring(2), 16));
            }
        }

        // RegionDistributed(uint256 indexed regionId, uint256 totalAmount, uint256 perPerson, uint256 leftoverAmount)
        // 수혜자에게 실제 분배된 누적 금액 = totalAmount 합산
        Event regionDistEvent = new Event("RegionDistributed", Arrays.asList(
                new TypeReference<Uint256>(true) {},   // regionId (indexed)
                new TypeReference<Uint256>() {},        // totalAmount
                new TypeReference<Uint256>() {},        // perPerson
                new TypeReference<Uint256>() {}         // leftoverAmount
        ));
        String regionDistSig = EventEncoder.encode(regionDistEvent);
        EthFilter regionDistFilter = new EthFilter(
                DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, platformAddress);
        regionDistFilter.addSingleTopic(regionDistSig);

        BigInteger distributedToRegions = BigInteger.ZERO;
        for (EthLog.LogResult<?> logResult : web3j.ethGetLogs(regionDistFilter).send().getLogs()) {
            Log logItem = (Log) logResult.get();
            String data = logItem.getData();
            if (data != null && data.length() >= 66) {
                // data = totalAmount(32) + perPerson(32) + leftoverAmount(32)
                distributedToRegions = distributedToRegions.add(dataWord(data, 0));
            }
        }

        return new TokenStatsResponse(totalMinted.toString(), totalBurned.toString(), distributedToRegions.toString());
    }

    // ==========================================
    // 내부 헬퍼 메서드
    // ==========================================

    /**
     * 특정 지역의 PENDING 상태 기부 총액을 이벤트 로그로 계산합니다.
     * PENDING = donateToRegion 이후 confirmRegionDonation / cancelRegionDonation 이 호출되지 않은 건
     */
    private BigInteger computePendingDonations(long regionId) throws Exception {
        String regionIdPadded = "0x" + String.format("%064x", regionId);

        // DonatedToRegion(uint256 indexed donationId, address indexed donor, uint256 indexed regionId, uint256 amount)
        Event donatedEvent = new Event("DonatedToRegion", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {},
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String donatedSig = EventEncoder.encode(donatedEvent);

        EthFilter donatedFilter = new EthFilter(
                DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, platformAddress);
        donatedFilter.addSingleTopic(donatedSig);
        donatedFilter.addNullTopic();               // donationId (any)
        donatedFilter.addNullTopic();               // donor (any)
        donatedFilter.addSingleTopic(regionIdPadded); // regionId (filtered)

        // donationId (topic[1] hex) → amount
        Map<String, BigInteger> donationAmounts = new LinkedHashMap<>();
        for (EthLog.LogResult<?> lr : web3j.ethGetLogs(donatedFilter).send().getLogs()) {
            Log logItem = (Log) lr.get();
            String donationIdHex = logItem.getTopics().get(1);
            BigInteger amount = dataWord(logItem.getData(), 0);
            donationAmounts.put(donationIdHex, amount);
        }

        if (donationAmounts.isEmpty()) return BigInteger.ZERO;

        // RegionDonationConfirmed(uint256 indexed donationId, uint256 indexed regionId, uint256 amount)
        Event confirmedEvent = new Event("RegionDonationConfirmed", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>(true) {},
                new TypeReference<Uint256>() {}
        ));
        String confirmedSig = EventEncoder.encode(confirmedEvent);

        EthFilter confirmedFilter = new EthFilter(
                DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, platformAddress);
        confirmedFilter.addSingleTopic(confirmedSig);
        confirmedFilter.addNullTopic();               // donationId (any)
        confirmedFilter.addSingleTopic(regionIdPadded); // regionId (filtered)

        Set<String> confirmedIds = new HashSet<>();
        for (EthLog.LogResult<?> lr : web3j.ethGetLogs(confirmedFilter).send().getLogs()) {
            confirmedIds.add(((Log) lr.get()).getTopics().get(1));
        }

        // RegionDonationCancelled(uint256 indexed donationId, address indexed donor)
        Event cancelledEvent = new Event("RegionDonationCancelled", Arrays.asList(
                new TypeReference<Uint256>(true) {},
                new TypeReference<Address>(true) {}
        ));
        String cancelledSig = EventEncoder.encode(cancelledEvent);

        EthFilter cancelledFilter = new EthFilter(
                DefaultBlockParameterName.EARLIEST, DefaultBlockParameterName.LATEST, platformAddress);
        cancelledFilter.addSingleTopic(cancelledSig);

        Set<String> cancelledIds = new HashSet<>();
        for (EthLog.LogResult<?> lr : web3j.ethGetLogs(cancelledFilter).send().getLogs()) {
            cancelledIds.add(((Log) lr.get()).getTopics().get(1));
        }

        // pendingAmount = 전체 - 확정된 것 - 취소된 것
        BigInteger pendingAmount = BigInteger.ZERO;
        for (Map.Entry<String, BigInteger> entry : donationAmounts.entrySet()) {
            if (!confirmedIds.contains(entry.getKey()) && !cancelledIds.contains(entry.getKey())) {
                pendingAmount = pendingAmount.add(entry.getValue());
            }
        }
        return pendingAmount;
    }

    private TransactionReceipt waitForReceipt(String txHash) throws Exception {
        return new PollingTransactionReceiptProcessor(web3j, 1000, 30)
                .waitForTransactionReceipt(txHash);
    }

    /** BigInteger hex topic → long 변환 */
    private long topicToLong(String hexTopic) {
        String hex = hexTopic.startsWith("0x") ? hexTopic.substring(2) : hexTopic;
        return new BigInteger(hex, 16).longValue();
    }

    /** data에서 wordIndex 번째 32-byte word를 BigInteger로 반환 */
    private BigInteger dataWord(String data, int wordIndex) {
        int start = 2 + wordIndex * 64;
        return new BigInteger(data.substring(start, start + 64), 16);
    }

    /** regionDonations 매핑에서 donationId에 해당하는 donor 주소 조회 */
    private String getRegionDonationDonor(long donationId) throws Exception {
        Function function = new Function(
                "regionDonations",
                Collections.singletonList(new Uint256(BigInteger.valueOf(donationId))),
                Arrays.asList(
                        new TypeReference<Address>() {},
                        TypeReference.create(Uint256.class),
                        TypeReference.create(Uint256.class),
                        new TypeReference<Uint8>() {}
                )
        );
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) throw new RuntimeException("기부 내역을 찾을 수 없습니다: donationId=" + donationId);
        return ((Address) result.get(0)).getValue();
    }

    /** settlements 매핑에서 settlementId에 해당하는 정산 정보 조회 */
    private SettlementTxResponse readSettlementDetails(long settlementId, String txHash) throws Exception {
        Function function = new Function(
                "settlements",
                Collections.singletonList(new Uint256(BigInteger.valueOf(settlementId))),
                Arrays.asList(
                        new TypeReference<Address>() {},
                        TypeReference.create(Uint256.class),
                        TypeReference.create(Uint256.class),
                        new TypeReference<Uint8>() {}
                )
        );
        List<Type<?>> result = callSmartContract(platformAddress, function);
        if (result.isEmpty()) throw new RuntimeException("정산 내역을 찾을 수 없습니다: settlementId=" + settlementId);
        String merchant = ((Address) result.get(0)).getValue();
        long totalAmount = ((BigInteger) result.get(1).getValue()).longValue();
        return new SettlementTxResponse(settlementId, merchant, totalAmount, txHash);
    }
}
