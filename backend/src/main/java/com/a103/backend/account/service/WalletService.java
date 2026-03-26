package com.a103.backend.account.service;

import com.a103.backend.account.dto.response.WalletBalanceResponse;
import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.AllocationResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.entity.User.RoleType;
import com.a103.backend.user.repository.UserRepository;

import java.math.BigInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final JwtTokenProvider jwtTokenProvider;

    public WalletBalanceResponse getWalletBalance(String authorizationHeader) {
        String token = extractToken(authorizationHeader);
        validateToken(token);

        Integer userId = jwtTokenProvider.getUserId(token);
        Account account = accountRepository.findById(userId)
                .orElseThrow(WalletException::walletNotFound);
        User user = userRepository.findById(userId).orElseThrow(WalletException::walletNotFound);

        if (account.getWalletAddress() == null || account.getWalletAddress().isBlank()) {
            throw WalletException.walletNotFound();
        }

        try {
            BigInteger balance;
            if (user.getRoleType() == RoleType.DONOR) {
                balance = blockchainManagerService.getDonorBalance(account.getWalletAddress());
            } else if (user.getRoleType() == RoleType.BENEFICIARY) {
                Integer regionCode = user.getRegionCode();
                AllocationResponse alloc = blockchainManagerService.getAllocation(regionCode.longValue(), account.getWalletAddress());
                balance = BigInteger.valueOf(alloc.getAvailable());
            } else {
                balance = blockchainManagerService.getStoreAccrued(account.getWalletAddress());
            }

            return new WalletBalanceResponse(account.getStatus().name(), balance.longValue()/1000);
        } catch (Exception exception) {
            throw WalletException.walletNotFound();
        }
    }

    private String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw WalletException.invalidAuthorizationHeader();
        }

        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw WalletException.invalidAuthorizationHeader();
        }
        return token;
    }

    private void validateToken(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw WalletException.invalidAccessToken();
        }
    }
}
