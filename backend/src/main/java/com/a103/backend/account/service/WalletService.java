package com.a103.backend.account.service;

import com.a103.backend.account.dto.response.WalletBalanceResponse;
import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.security.JwtTokenProvider;
import java.math.BigInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {

    private final AccountRepository accountRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final JwtTokenProvider jwtTokenProvider;

    public WalletBalanceResponse getWalletBalance(String authorizationHeader) {
        String token = extractToken(authorizationHeader);
        validateToken(token);

        Integer userId = jwtTokenProvider.getUserId(token);
        Account account = accountRepository.findById(userId)
                .orElseThrow(WalletException::walletNotFound);

        if (account.getWalletAddress() == null || account.getWalletAddress().isBlank()) {
            throw WalletException.walletNotFound();
        }

        try {
            BigInteger balance = blockchainManagerService.getDonorBalance(account.getWalletAddress());
            return new WalletBalanceResponse(account.getStatus().name(), balance.longValue());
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
