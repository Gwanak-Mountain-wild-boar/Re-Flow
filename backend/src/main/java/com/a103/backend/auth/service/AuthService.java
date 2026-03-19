package com.a103.backend.auth.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.auth.dto.request.DonorSignupRequest;
import com.a103.backend.auth.dto.request.LoginRequest;
import com.a103.backend.auth.dto.response.LoginResponse;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(AuthException::userNotFound);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw AuthException.invalidPassword();
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        return new LoginResponse(accessToken);
    }

    @Transactional
    public LoginResponse signupDonor(DonorSignupRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw AuthException.emailAlreadyExists();
        }

        Account account = accountRepository.save(Account.builder()
                .accountId(accountRepository.getNextAccountId())
                .accountType(Account.AccountType.USER)
                .status(Account.AccountStatus.ACTIVATED)
                .encryptedWalletKey(generateAccountValue("key"))
                .walletAddress(generateAccountValue("wallet"))
                .build());

        User user = userRepository.save(User.builder()
                .account(account)
                .categoryCode(null)
                .roleType(User.RoleType.DONOR)
                .name(request.name())
                .email(request.email())
                .bankAccount(request.account())
                .passwordHash(passwordEncoder.encode(request.password()))
                .pinCodeHash(passwordEncoder.encode(request.pin()))
                .regionId(null)
                .latitude(null)
                .longitude(null)
                .build());

        return new LoginResponse(jwtTokenProvider.generateAccessToken(user));
    }

    private String generateAccountValue(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
