package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.AllocationResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.common.util.TokenUnitConverter;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.BigInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AllocationQueryService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final TransactionRepository transactionRepository;

    /**
     * 수혜자의 현재 사용 가능 잔액을 표시 토큰 기준으로 조회
     */
    public BigDecimal getAvailableBalance(Integer beneficiaryId) {
        try {
            User beneficiary = userRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException(
                            "USER_NOT_FOUND",
                            "사용자를 찾을 수 없습니다.",
                            HttpStatus.NOT_FOUND
                    ));

            if (beneficiary.getRegionCode() == null) {
                throw new BusinessException(
                        "REGION_NOT_FOUND",
                        "수혜자의 지역 정보가 없습니다.",
                        HttpStatus.BAD_REQUEST
                );
            }

            Account account = accountRepository.findById(beneficiaryId)
                    .orElseThrow(() -> new BusinessException(
                            "ACCOUNT_NOT_FOUND",
                            "계정을 찾을 수 없습니다.",
                            HttpStatus.NOT_FOUND
                    ));

            AllocationResponse available = blockchainManagerService.getAllocation(
                    beneficiary.getRegionCode().longValue(),
                    account.getWalletAddress()
            );

            BigInteger rawAvailable = BigInteger.valueOf(available.getAvailable());
            return TokenUnitConverter.rawToDisplayToken(rawAvailable);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(
                    "ALLOCATION_QUERY_FAILED",
                    "사용 가능 잔액 조회에 실패했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    /**
     * 특정 수혜자의 해당 월 배정액 총합을 표시 토큰 기준으로 조회
     */
    public BigDecimal getMonthlyAllowance(Integer beneficiaryId, String period) {
        if (beneficiaryId == null) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "beneficiaryId is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (period == null || !period.matches("^\\d{6}$")) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "period must be in yyyymm format",
                    HttpStatus.BAD_REQUEST
            );
        }

        BigDecimal monthlyAllowance = transactionRepository.sumTokenAmountByReceiverIdAndPeriodAndType(
                beneficiaryId,
                period,
                Transaction.TransactionType.DISTRIBUTION
        );

        return monthlyAllowance == null ? BigDecimal.ZERO : monthlyAllowance;
    }
}