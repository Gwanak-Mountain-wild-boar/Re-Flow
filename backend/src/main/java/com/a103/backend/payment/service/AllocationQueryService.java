package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.AllocationResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigInteger;

/**
 * 결제 정책 검증에 필요한 배정금/잔액 조회 서비스.
 *
 * 온체인 배정 잔액 조회와 오프체인 월 배정액 집계를 담당한다.
 * PaymentService가 P1, P2 정책 검증 시 공통 조회 용도로 사용한다.
 */
@Service
@RequiredArgsConstructor
public class AllocationQueryService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final TransactionRepository transactionRepository;

    /**
     * 수혜자의 현재 사용 가능 잔액을 조회한다.
     *
     * 온체인 allocation 상태를 기준으로 조회하며,
     * P1 잔액 검증에 사용된다.
     */
    public Long getAvailableBalance(Integer beneficiaryId) {
        try {
            User beneficiary = userRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "사용자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

            if (beneficiary.getRegionCode() == null) {
                throw new BusinessException("REGION_NOT_FOUND", "수혜자의 지역 정보가 없습니다.", HttpStatus.BAD_REQUEST);
            }

            Account account = accountRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException("ACCOUNT_NOT_FOUND", "계정을 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

            AllocationResponse available = blockchainManagerService.getAllocation(
                    beneficiary.getRegionCode().longValue(),
                    account.getWalletAddress()
            );

            return available.getAvailable();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("ALLOCATION_QUERY_FAILED", "사용 가능 잔액 조회에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 특정 수혜자의 해당 월 배정액 총합을 조회한다.
     *
     * DISTRIBUTION 거래를 기준으로 월 배정액을 집계하며,
     * P2 가맹점 월 소비 한도 검증에 사용된다.
     */
    public Long getMonthlyAllowance(Integer beneficiaryId, String period) {
        if (beneficiaryId == null) {
            throw new BusinessException("INVALID_REQUEST", "beneficiaryId is required", HttpStatus.BAD_REQUEST);
        }

        if (period == null || !period.matches("^\\d{6}$")) {
            throw new BusinessException("INVALID_REQUEST", "period must be in yyyymm format", HttpStatus.BAD_REQUEST);
        }

        Long monthlyAllowance = transactionRepository.sumAmountByReceiverIdAndPeriodAndType(
                beneficiaryId,
                period,
                Transaction.TransactionType.DISTRIBUTION
        );

        return monthlyAllowance == null ? 0L : monthlyAllowance;
    }
}