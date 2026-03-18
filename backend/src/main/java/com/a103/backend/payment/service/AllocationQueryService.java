package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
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

@Service
@RequiredArgsConstructor
public class AllocationQueryService {
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final TransactionRepository transactionRepository;

    public Long getAvailableBalance(Integer beneficiaryId){
        try {
            User beneficiary = userRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "사용자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

            if (beneficiary.getRegionCode() == null) {
                throw new BusinessException("REGION_NOT_FOUND", "수혜자의 지역 정보가 없습니다.", HttpStatus.BAD_REQUEST);
            }

            Account account = accountRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException("ACCOUNT_NOT_FOUND", "계정을 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

            BigInteger available = blockchainManagerService.getAllocationAvailable(
                    beneficiary.getRegionCode().longValue(),
                    account.getWalletAddress()
            );

            return available.longValue();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("ALLOCATION_QUERY_FAILED", "사용 가능 잔액 조회에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    public Long getMonthlyAllowance(Integer beneficiaryId, String period){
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