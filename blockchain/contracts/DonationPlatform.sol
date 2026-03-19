// SPDX-License-Identifier: MIT
pragma solidity ^0.8.20;

import "@openzeppelin/contracts/token/ERC20/IERC20.sol";
import "@openzeppelin/contracts/utils/ReentrancyGuard.sol";

// 플랫폼 컨트랙트가 호출할 DonationToken의 인터페이스 정의
interface IDonationToken is IERC20 {
    function transferByAdmin(address from, address to, uint256 amount) external;
    function mint(address to, uint256 amount) external;
    function burn(address from, uint256 amount) external;
}

/**
 * @title DonationPlatform
 * @dev 기부, 지역 풀 배분, 결제, 정산 로직을 온체인 상에서 관리하는 
 *      핵심 플랫폼 스마트 컨트랙트입니다.
 */
contract DonationPlatform is ReentrancyGuard {
    // ==========================================
    // 1. 역할(Roles) & 상태 변수(State Variables)
    // ==========================================
    
    // 시스템 내의 계정 역할을 정의합니다.
    enum Role { NONE, DONOR, BENEFICIARY, STORE, PLATFORM }
    
    // 지갑 주소별 역할을 저장하는 매핑
    mapping(address => Role) public roles;
    // 플랫폼 운영자(관리자) 주소
    address public platformAdmin;
    // 사용할 기부용 ERC20 토큰의 인터페이스 인스턴스
    IDonationToken public donationToken;
    // 1 네이티브 코인(예: MATIC) 당 발행되는 DNT 토큰의 비율 (예시: 1 MATIC = 1000 DNT)
    uint256 public rate = 1000; 

    // ==========================================
    // 2. 핵심 데이터 구조(Data Structures)
    // ==========================================
    
    // 지역 풀: 특정 지역에 모인 기금 상태
    struct RegionPool {
        uint256 minThreshold;       // 배분을 위해 달성해야 할 최소 모금액
        uint256 currentBalance;     // 현재 이 지역 풀에 모인 토큰 양
        uint256 carryOverBalance;   // 지난 번 배분 때 최소 모금액 미달로 이월된 금액
        bool active;                // 이 지역 풀이 활성화되어 있는지 여부
    }

    // 수혜자 배분정보: 수혜자가 부여받은 기부금 상태
    struct Allocation {
        uint256 totalAllocated;     // 누적으로 부여받은 총 토큰 양
        uint256 spent;              // 상점에서 이미 결제에 사용한 토큰 양
        bool exists;                // 배분 정보가 초기화(존재)되었는지 여부
    }

    // 상점 결제 상태
    enum SpendStatus { SUCCESS, CANCELLED }
    
    // 개별 결제(Spend) 내역
    struct Spend {
        address beneficiary;        // 결제한 수혜자 주소
        address store;           // 결제받은 상점 주소
        uint256 regionId;           // 어느 지역 풀에서 사용된 것인지의 ID
        uint256 amount;             // 결제한 토큰 금액
        uint256 timestamp;          // 결제 시점 타임스탬프
        SpendStatus status;         // 결제 성공 또는 취소 상태
    }

    // 정산 진행 상태
    enum SettlementStatus { REQUESTED, APPROVED, PAID, REJECTED }
    
    // 상점의 정산 요청 내역
    struct Settlement {
        address store;           // 정산을 요청한 상점 주소
        uint256 totalAmount;        // 요청한 정산 토큰 총액
        uint256 createdAt;          // 정산 요청 시점
        SettlementStatus status;    // 진행 상태 (요청됨, 승인됨, 지급됨 등)
    }

    // 기부 상태
    enum DonationStatus { PENDING, CONFIRMED, CANCELLED }
    
    // 개별 지역 단위 기부 내역
    struct RegionDonation {
        address donor;              // 기부자 주소
        uint256 regionId;           // 기부한 지역 ID
        uint256 amount;             // 기부한 토큰 금액
        DonationStatus status;      // 기부 상태 (대기, 확정, 취소)
    }

    // ==========================================
    // 3. 기록 스토리지(Mappings) 및 카운터(Counters)
    // ==========================================
    
    // 지역ID(예: 법정동 코드)별 지역 풀 정보
    mapping(uint256 => RegionPool) public regionPools; 
    
    // 지역ID -> 수혜자 주소 -> 배당금 정보 맵핑
    mapping(uint256 => mapping(address => Allocation)) public allocations; 
    
    // 순차적으로 증가하는 결제 트랜잭션 ID
    uint256 public spendCounter;
    // 결제 ID -> 결제 상세 내역 맵핑
    mapping(uint256 => Spend) public spends;

    // 순차적으로 증가하는 정산 요청 ID
    uint256 public settlementCounter;
    // 정산 ID -> 정산 상세 내역 맵핑
    mapping(uint256 => Settlement) public settlements;
    // 상점 주소별 정산 가능한 누적 수입금
    mapping(address => uint256) public storeAccrued;

    // 순차적으로 증가하는 지역 단위 기부 ID
    uint256 public regionDonationCounter;
    // 기부 ID -> 기부 상세 내역 맵핑
    mapping(uint256 => RegionDonation) public regionDonations;

    // 지역 분배 상태 (청크 기반 분배 지원)
    struct DistributionState {
        uint256 lockedAmount;       // 분배용으로 잠긴 토큰 총액
        uint256 totalDistributed;   // 현재까지 실제 분배된 누적 금액
        uint256 amountPerPerson;    // 1회 분배 시 1인당 지급액 (최초 청크에서 결정)
        bool active;                // 분배 진행 중 여부
    }
    // 지역ID -> 현재 진행 중인 분배 상태
    mapping(uint256 => DistributionState) public distributionStates;

    // ==========================================
    // 4. 이벤트(Events) - 오프체인 모니터링 용도
    // ==========================================
    event DonationTokenPurchased(address indexed donor, uint256 coinAmount, uint256 tokenAmount);
    event DonorTokenRefunded(address indexed donor, uint256 amount);
    event DonatedToRegion(uint256 indexed donationId, address indexed donor, uint256 indexed regionId, uint256 amount);
    event RegionDonationCancelled(uint256 indexed donationId, address indexed donor);
    event RegionDonationConfirmed(uint256 indexed donationId, uint256 indexed regionId, uint256 amount);
    event RegionCarryOver(uint256 indexed regionId, uint256 totalAmount);
    event RegionDistributed(uint256 indexed regionId, uint256 totalAmount, uint256 perPerson, uint256 leftoverAmount);
    event RegionFundsCollected(uint256 indexed regionId, uint256 lockedAmount);
    event RegionChunkDistributed(uint256 indexed regionId, uint256 count, uint256 amountPerPerson);
    event Spent(uint256 indexed spendId, address indexed beneficiary, address indexed store, uint256 regionId, uint256 amount);
    event SpendCancelled(uint256 indexed spendId, address indexed initiator);
    event SettlementRequested(uint256 indexed settlementId, address indexed store, uint256 amount);
    event SettlementApproved(uint256 indexed settlementId);
    event SettlementPaid(uint256 indexed settlementId, address indexed store, uint256 totalAmount);

    // ==========================================
    // 5. 접근 제어자(Modifiers)
    // ==========================================
    
    // 플랫폼 관리자 혹은 PLATFORM 역할이 부여된 주소만 호출 가능하게 제한합니다.
    modifier onlyPlatform() {
        require(msg.sender == platformAdmin || roles[msg.sender] == Role.PLATFORM, unicode"Unauthorized: Platform only (플랫폼 권한만 가능합니다)");
        _;
    }

    // 지정된 특정 역할(DONOR, BENEFICIARY, STORE 등)을 가진 주소만 호출 가능하게 제한합니다.
    modifier onlyRole(Role _role) {
        require(roles[msg.sender] == _role, unicode"Unauthorized: Invalid role (허가되지 않은 역할입니다)");
        _;
    }

    /**
     * @notice 컨트랙트를 배포할 때 초기화 합니다.
     * @param _tokenAddress 배포된 기부 전용 ERC20 토큰의 주소
     */
    constructor(address _tokenAddress) {
        platformAdmin = msg.sender;
        roles[msg.sender] = Role.PLATFORM;
        donationToken = IDonationToken(_tokenAddress);
    }

    // ==========================================
    // 6. 외부 공개 함수들 (External/Public Interfaces)
    // ==========================================

    /// @notice 기부금 교환 비율을 새로 설정합니다 (플랫폼 전용).
    /// @param _rate 1 코인당 발행해줄 기부 토큰 개수
    function setRate(uint256 _rate) external onlyPlatform {
        rate = _rate;
    }

    /// @notice 특정 지갑 주소에 역할을 부여합니다 (플랫폼 전용).
    /// @param account 역할을 부여할 지갑 주소
    /// @param role 부여할 역할 (예: Role.DONOR, Role.STORE 등)
    function setRole(address account, Role role) external onlyPlatform {
        roles[account] = role;
    }

    /// @notice 특정 지역의 기부 풀(Region Pool)을 초기화하고 활성화합니다 (플랫폼 전용).
    /// @param regionId 지역 구분을 위한 ID (예: 법정동 단위 등)
    /// @param minThreshold 기부금이 실제 수혜자에게 배분되기 위한 최소 모집 목표액
    function setupRegionPool(uint256 regionId, uint256 minThreshold) external onlyPlatform {
        regionPools[regionId] = RegionPool({
            minThreshold: minThreshold,
            currentBalance: 0,
            carryOverBalance: 0,
            active: true
        });
    }

    /* ------------------------------------------
       A. 기부 흐름 (Donation Flow)
    ------------------------------------------ */
    
    /// @notice 기부자가 웹/앱에서 원화(PG)로 결제한 것이 확인되면, 플랫폼(백엔드)이 호출하여 토큰을 발행해줍니다.
    /// @dev 이 트랜잭션의 가스비는 API를 호출하는 백엔드 관리자 지갑에서 지불됩니다.
    /// @param donor 토큰을 수령할 기부자의 지갑 주소
    /// @param amount 결제 금액 (원화). 1,000원 = 1.000 DNT (decimals=3 적용)
    function buyDonationToken(address donor, uint256 amount) external onlyPlatform nonReentrant {
        require(amount > 0, unicode"Zero amount (발행할 토큰이 0보다 커야 합니다)");
        
        // 기부자에게 토큰 발행 (amount 단위 = 원화 = 최소 토큰 단위, 1,000 units = 1.000 토큰)
        donationToken.mint(donor, amount);
        
        emit DonationTokenPurchased(donor, amount, amount);
    }

    /// @notice 기부자가 아직 기부하지 않은 보유 토큰을 원화 환불 처리할 때 호출합니다 (플랫폼 전용).
    /// @dev 백엔드에서 오프체인 원화 환불을 처리한 뒤 이 함수를 호출하여 온체인 토큰을 소각합니다.
    /// @param donor 환불받을 기부자의 지갑 주소
    /// @param amount 소각할 토큰 수량 (환불 금액)
    function refundDonorToken(address donor, uint256 amount) external onlyPlatform nonReentrant {
        require(amount > 0, unicode"Zero amount (환불할 토큰이 0보다 커야 합니다)");
        require(donationToken.balanceOf(donor) >= amount, unicode"Insufficient balance (기부자의 토큰 잔액이 부족합니다)");

        donationToken.burn(donor, amount);

        emit DonorTokenRefunded(donor, amount);
    }

    /// @notice 기부자가 자신이 보유한 기부 토큰을 특정 지역의 풀로 보냅니다.
    /// @dev 기부자는 이 함수 호출 전에 토큰 컨트랙트에서 이 플랫폼 컨트랙트로 `approve`를 먼저 해두어야 합니다.
    /// @param regionId 기부금을 보낼 지역 ID
    /// @param amount 보낼 기부 토큰의 수량
    function donateToRegion(address donor, uint256 regionId, uint256 amount) external onlyPlatform nonReentrant {
        require(regionPools[regionId].active, unicode"Region inactive (해당 지역 풀이 비활성화 상태입니다)");
        require(amount > 0, unicode"Zero amount (기부액은 0보다 커야 합니다)");

        // 기부자의 토큰을 플랫폼 컨트랙트가 가져옵니다. (transferFrom 호출)
        donationToken.transferByAdmin(donor, address(this), amount);

        regionDonationCounter++;
        // 처음 기부하면 '대기(PENDING)' 상태가 됩니다.
        regionDonations[regionDonationCounter] = RegionDonation({
            donor: donor,
            regionId: regionId,
            amount: amount,
            status: DonationStatus.PENDING
        });

        emit DonatedToRegion(regionDonationCounter, donor, regionId, amount);
    }

    /// @notice 기부가 확정되기 전(PENDING 상태)에 기부를 취소하고 토큰을 돌려받습니다.
    /// @param donationId 취소하려는 기부 내역 ID
    function cancelRegionDonation(address donor, uint256 donationId) external onlyPlatform nonReentrant {
        RegionDonation storage d = regionDonations[donationId];
        require(d.donor == donor, unicode"Not owner (해당 기부의 당사자가 아닙니다)");
        require(d.status == DonationStatus.PENDING, unicode"Not cancellable (취소할 수 없는 상태입니다)");

        // 상태를 취소 상태로 업데이트
        d.status = DonationStatus.CANCELLED;
        
        // 맡겨둔 기부 토큰을 기부자에게 환불 처리
        donationToken.transferByAdmin(address(this), donor, d.amount);

        emit RegionDonationCancelled(donationId, donor);
    }

    /// @notice 플랫폼이 대기 상태인 기부를 최종적으로 확정(CONFIRMED)하여 해당 지역 풀의 잔액에 더합니다.
    /// @param donationId 확정할 기부 내역 ID
    function confirmRegionDonation(uint256 donationId) external onlyPlatform {
        RegionDonation storage d = regionDonations[donationId];
        require(d.status == DonationStatus.PENDING, unicode"Not pending (대기 상태의 기부만 확정할 수 있습니다)");

        // 상태를 확정으로 업데이트
        d.status = DonationStatus.CONFIRMED;

        // 지역 풀의 현재 잔액(currentBalance)에 기부액 추가
        RegionPool storage pool = regionPools[d.regionId];
        pool.currentBalance += d.amount;

        emit RegionDonationConfirmed(donationId, d.regionId, d.amount);
    }

    /// @notice 여러 건의 PENDING 기부를 한 번에 일괄 확정합니다 (분배 시작 전 호출용).
    /// @dev PENDING이 아닌 건은 조용히 스킵합니다. 분배 진행 중에는 호출 불가합니다.
    /// @param donationIds 확정할 기부 내역 ID 배열
    function confirmRegionDonationBatch(uint256[] calldata donationIds) external onlyPlatform {
        for (uint256 i = 0; i < donationIds.length; i++) {
            RegionDonation storage d = regionDonations[donationIds[i]];
            if (d.status != DonationStatus.PENDING) continue;

            d.status = DonationStatus.CONFIRMED;
            regionPools[d.regionId].currentBalance += d.amount;

            emit RegionDonationConfirmed(donationIds[i], d.regionId, d.amount);
        }
    }

    /* ------------------------------------------
       B. 지역 분배 및 만료 처리 (Distribution & Expiry)
    ------------------------------------------ */

    /// @notice [1단계] 지역 풀 자금을 수집하고 분배용으로 잠급니다.
    /// @dev 현재 잔고+이월금을 잠급니다. 최소 목표액 미달 시 자동으로 이월 처리되고 함수가 종료됩니다.
    /// @param regionId 처리할 지역 ID
    function collectRegionFunds(uint256 regionId) external onlyPlatform {
        require(!distributionStates[regionId].active, unicode"Distribution in progress (이미 분배 진행 중입니다)");

        RegionPool storage pool = regionPools[regionId];

        // 확정 기부금 + 이월 잔고 합산
        uint256 total = pool.currentBalance + pool.carryOverBalance;

        // 2. 최소 목표액 미달 시 이월 처리 후 종료
        if (total < pool.minThreshold) {
            pool.carryOverBalance = total;
            pool.currentBalance = 0;
            emit RegionCarryOver(regionId, total);
            return;
        }

        // 3. 자금을 잠금 상태로 전환 (풀 잔고 초기화)
        distributionStates[regionId] = DistributionState({
            lockedAmount: total,
            totalDistributed: 0,
            amountPerPerson: 0,
            active: true
        });
        pool.currentBalance = 0;
        pool.carryOverBalance = 0;

        emit RegionFundsCollected(regionId, total);
    }

    /// @notice [2단계] 잠긴 자금으로 수혜자 청크에게 토큰을 분배합니다.
    /// @dev 백엔드에서 계산한 1인당 금액을 파라미터로 전달합니다. 전체 수혜자를 청크로 나눠 반복 호출 가능합니다.
    ///      최초 청크 호출 시 1인당 금액이 확정되며, 이후 호출에서는 동일한 값만 허용됩니다.
    /// @param regionId 처리할 지역 ID
    /// @param beneficiaries 이번 청크의 수혜자 주소 목록
    /// @param amountPerPerson 수혜자 1인당 지급할 토큰 금액 (백엔드에서 계산)
    function distributeChunk(uint256 regionId, address[] calldata beneficiaries, uint256 amountPerPerson) external onlyPlatform {
        DistributionState storage dist = distributionStates[regionId];
        require(dist.active, unicode"No active distribution (진행 중인 분배가 없습니다)");
        require(beneficiaries.length > 0, unicode"No beneficiaries (수혜자 목록이 비어있습니다)");

        // 최초 청크 호출 시 1인당 금액 고정; 이후 호출에서는 일관성 검증
        if (dist.amountPerPerson == 0) {
            require(amountPerPerson > 0, unicode"Invalid amount (1인당 금액은 0보다 커야 합니다)");
            dist.amountPerPerson = amountPerPerson;
        } else {
            require(dist.amountPerPerson == amountPerPerson, unicode"Amount mismatch (이전 청크와 1인당 금액이 다릅니다)");
        }

        uint256 totalChunk = amountPerPerson * beneficiaries.length;
        require(dist.lockedAmount >= totalChunk, unicode"Insufficient locked funds (잠긴 자금이 부족합니다)");

        // 수혜자 배분 상태(Allocation) 업데이트
        for (uint256 i = 0; i < beneficiaries.length; i++) {
            Allocation storage alloc = allocations[regionId][beneficiaries[i]];
            alloc.totalAllocated += amountPerPerson;
            alloc.exists = true;
        }

        dist.lockedAmount -= totalChunk;
        dist.totalDistributed += totalChunk;

        emit RegionChunkDistributed(regionId, beneficiaries.length, amountPerPerson);
    }

    /// @notice [3단계] 모든 청크 분배 완료 후 짜투리 잔액을 이월 처리하고 분배를 종료합니다.
    /// @param regionId 처리할 지역 ID
    function finalizeDistribution(uint256 regionId) external onlyPlatform {
        DistributionState storage dist = distributionStates[regionId];
        require(dist.active, unicode"No active distribution (진행 중인 분배가 없습니다)");

        uint256 leftover = dist.lockedAmount;
        uint256 totalDistributed = dist.totalDistributed;
        uint256 amountPerPerson = dist.amountPerPerson;

        // 짜투리 잔액은 다음 회차로 이월
        if (leftover > 0) {
            regionPools[regionId].carryOverBalance = leftover;
        }

        // 분배 상태 초기화
        dist.active = false;
        dist.lockedAmount = 0;
        dist.totalDistributed = 0;
        dist.amountPerPerson = 0;

        emit RegionDistributed(regionId, totalDistributed, amountPerPerson, leftover);
    }

    /* ------------------------------------------
       C. 결제 및 취소 (수혜자 <-> 상점) (Spend & Cancel)
    ------------------------------------------ */
    
    /// @notice 수혜자가 할당 받은 예산 내에서 승인된 상점(상점)에 토큰 결제를 처리합니다.
    /// @param regionId 자금을 배분받은 지역 풀 ID
    /// @param store 결제할 상점의 주소
    /// @param amount 결제할 금액
    function spendAtStore(address beneficiary, uint256 regionId, address store, uint256 amount) external onlyPlatform nonReentrant {
        require(roles[store] == Role.STORE, unicode"Not store (결제 대상이 상점으로 등록되지 않았습니다)");

        require(roles[beneficiary] == Role.BENEFICIARY, unicode"Not beneficiary");
        Allocation storage alloc = allocations[regionId][beneficiary];
        require(alloc.exists, unicode"No allocation (배정된 기부금이 없습니다)");

        // 잔여 가용액 확인 (총 할당액 - 기사용액)
        uint256 available = alloc.totalAllocated - alloc.spent;
        require(available >= amount, unicode"Insufficient allocation (결제 잔액이 부족합니다)");

        // 수혜자의 사용된 금액(spent) 증가 및 상점의 누적수익(accrued) 증가
        alloc.spent += amount;
        storeAccrued[store] += amount;

        // 결제 내역 기록
        spendCounter++;
        spends[spendCounter] = Spend({
            beneficiary: beneficiary,
            store: store,
            regionId: regionId,
            amount: amount,
            timestamp: block.timestamp,
            status: SpendStatus.SUCCESS
        });

        emit Spent(spendCounter, beneficiary, store, regionId, amount);
    }

    /// @notice 이미 완료된 결제를 취소하여 수혜자의 잔고를 복구하고, 상점의 누적수익을 차감합니다.
    /// @param spendId 취소할 결제 내역 ID
    function cancelSpend(address caller, uint256 spendId) external onlyPlatform nonReentrant {
        Spend storage s = spends[spendId];
        require(s.status == SpendStatus.SUCCESS, unicode"Not cancellable (취소할 수 없는 결제상태입니다)");

        // 결제를 한 수혜자 본인, 상점, 혹은 플랫폼 관리자만이 취소 요청을 할 수 있습니다.
        bool isBeneficiary = (caller == s.beneficiary);
        bool isStore = (caller == s.store);
        bool isPlatform = (caller == platformAdmin || roles[caller] == Role.PLATFORM);
        
        require(isBeneficiary || isStore || isPlatform, unicode"Not authorized (취소 권한이 없습니다)");

        // 상태를 취소로 변경
        s.status = SpendStatus.CANCELLED;

        // 롤백을 위해 수혜자의 할당량 정보 가져옴
        Allocation storage alloc = allocations[s.regionId][s.beneficiary];
        require(alloc.exists, unicode"Allocation missing (할당량 정보가 누락되었습니다)");

        // 결제 무효 처리: 수혜자의 기이용액은 차감(-)시키고, 상점의 누적금액도 차감(-)
        alloc.spent -= s.amount;
        storeAccrued[s.store] -= s.amount;

        emit SpendCancelled(spendId, caller);
    }

    /* ------------------------------------------
       D. 정산 프로세스 (상점 -> 플랫폼) (Settlement Process)
    ------------------------------------------ */
    
    /// @notice 상점이 결제로 올린 누적수익 중 정산을 플랫폼 측에 요청합니다.
    /// @param amount 정산 신청할 토큰 금액 (부분 신청 가능)
    function requestSettlement(address store, uint256 amount) external onlyPlatform nonReentrant {
        require(storeAccrued[store] >= amount, unicode"Insufficient accrued (요청하신 정산 금액보다 누적 수익이 적습니다)");

        // 선제적으로 상점의 누적 잔고를 깎아둡니다 
        storeAccrued[store] -= amount;

        // 새로운 정산 요청서 생성
        settlementCounter++;
        settlements[settlementCounter] = Settlement({
            store: store,
            totalAmount: amount,
            createdAt: block.timestamp,
            status: SettlementStatus.REQUESTED
        });

        emit SettlementRequested(settlementCounter, store, amount);
    }

    /// @notice 들어온 상점의 정산 요청 내역을 플랫폼 측에서 확인 후 '승인' 상태로 변경합니다.
    /// @param settlementId 정산 요청 ID
    function approveSettlement(uint256 settlementId) external onlyPlatform {
        Settlement storage st = settlements[settlementId];
        require(st.status == SettlementStatus.REQUESTED, unicode"Not requested (정산 요청된 상태가 아닙니다)");

        st.status = SettlementStatus.APPROVED;
        emit SettlementApproved(settlementId);
    }

    /// @notice 승인된 정산 요청에 대해 오프체인(원화) 지급이 완료되었음을 확인하고, 해당하는 기부 토큰을 소각합니다.
    /// @param settlementId 정산 요청 ID
    function paySettlement(uint256 settlementId) external onlyPlatform nonReentrant {
        Settlement storage st = settlements[settlementId];
        require(st.status == SettlementStatus.APPROVED, unicode"Not approved (이미 승인된 정산만 지급할 수 있습니다)");

        // 상태를 '지급완료(PAID)'로 기록
        st.status = SettlementStatus.PAID;
        
        // 오프체인 원화 정산이 완료되었으므로, 플랫폼 컨트랙트가 보관 중인 해당 토큰을 소각(Burn) 처리
        donationToken.burn(address(this), st.totalAmount);

        emit SettlementPaid(settlementId, st.store, st.totalAmount);
    }

    /// @notice 사용자들이 기부 시 보내왔던 이더리움/매틱(Native Coin) 잔고를 플랫폼 지갑으로 이체합니다.
    function withdrawPlatformFunds() external onlyPlatform {
        uint256 balance = address(this).balance;
        require(balance > 0, unicode"No funds (출금할 자금이 없습니다)");
        
        (bool success, ) = payable(platformAdmin).call{value: balance}("");
        require(success, unicode"Withdraw failed (출금에 실패했습니다)");
    }
}
