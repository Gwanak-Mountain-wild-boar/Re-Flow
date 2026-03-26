package com.a103.backend.auth.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.auth.dto.request.BeneficiarySignupRequest;
import com.a103.backend.auth.dto.request.DonorSignupRequest;
import com.a103.backend.auth.dto.request.LoginRequest;
import com.a103.backend.auth.dto.request.StoreSignupRequest;
import com.a103.backend.auth.dto.response.LoginResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;
import com.a103.backend.user.entity.StoreCategory;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.StoreCategoryRepository;
import com.a103.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final StoreCategoryRepository storeCategoryRepository;
    private final RegionRepository regionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final BlockchainManagerService blockchainManagerService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(AuthException::userNotFound);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw AuthException.invalidPassword();
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        return new LoginResponse(accessToken, user.getUserId(), user.getName(), user.getRoleType());
    }

    @Transactional(readOnly = true)
    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw AuthException.invalidAuthorizationHeader();
        }

        String accessToken = authorizationHeader.substring(7).trim();
        if (accessToken.isEmpty()) {
            throw AuthException.invalidAuthorizationHeader();
        }

        if (!jwtTokenProvider.validateToken(accessToken)) {
            throw AuthException.invalidAccessToken();
        }
    }

    @Transactional
    public LoginResponse signupDonor(DonorSignupRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw AuthException.emailAlreadyExists();
        }

        User user = createUser(
                request.email(),
                request.password(),
                request.name(),
                request.account(),
                request.pin(),
                User.RoleType.DONOR,
                null,
                null
        );

        return new LoginResponse(
                jwtTokenProvider.generateAccessToken(user),
                user.getUserId(),
                user.getName(),
                user.getRoleType()
        );
    }

    @Transactional
    public LoginResponse signupBeneficiary(BeneficiarySignupRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw AuthException.emailAlreadyExists();
        }

        if (request.getDocument() == null || request.getDocument().isEmpty()) {
            throw AuthException.documentRequired();
        }

        User user = createUser(
                request.getEmail(),
                request.getPassword(),
                request.getName(),
                null,
                request.getPin(),
                User.RoleType.BENEFICIARY,
                null,
                null
        );

        return new LoginResponse(
                jwtTokenProvider.generateAccessToken(user),
                user.getUserId(),
                user.getName(),
                user.getRoleType()
        );
    }

    @Transactional
    public LoginResponse signupStore(StoreSignupRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw AuthException.emailAlreadyExists();
        }

        if (request.getDocument() == null || request.getDocument().isEmpty()) {
            throw AuthException.documentRequired();
        }

        Integer regionCode;
        try {
            regionCode = Integer.valueOf(request.getRegionCode());
        } catch (NumberFormatException exception) {
            throw AuthException.invalidRegionCode();
        }

        Region region = regionRepository.findById(regionCode)
                .orElseThrow(AuthException::invalidRegionCode);

        StoreCategory category = storeCategoryRepository.findByCategoryName(request.getCategory())
                .orElseThrow(AuthException::invalidStoreCategory);

        User user = createUser(
                request.getEmail(),
                request.getPassword(),
                request.getName(),
                request.getAccount(),
                request.getPin(),
                User.RoleType.STORE,
                category.getCategoryCode(),
                region.getRegionId()
        );

        return new LoginResponse(
                jwtTokenProvider.generateAccessToken(user),
                user.getUserId(),
                user.getName(),
                user.getRoleType()
        );
    }

    private User createUser(
            String email,
            String password,
            String name,
            String bankAccount,
            String pin,
            User.RoleType roleType,
            String categoryCode,
            Integer regionCode
    ) {
        String[] wallet;
        try {
            wallet = blockchainManagerService.createCustodialWallet();
        } catch (Exception exception) {
            throw AuthException.walletCreationFailed();
        }

        Account account = accountRepository.save(Account.builder()
                .accountId(accountRepository.getNextAccountId())
                .accountType(Account.AccountType.USER)
                .status(Account.AccountStatus.ACTIVATED)
                .encryptedWalletKey(wallet[1])
                .walletAddress(wallet[0])
                .build());

        User user = userRepository.save(User.builder()
                .account(account)
                .categoryCode(categoryCode)
                .roleType(roleType)
                .name(name)
                .email(email)
                .bankAccount(bankAccount)
                .passwordHash(passwordEncoder.encode(password))
                .pinCodeHash(passwordEncoder.encode(pin))
                .regionCode(regionCode)
                .build());

        try {
            blockchainManagerService.assignRole(account.getWalletAddress(), toBlockchainRole(roleType));
        } catch (Exception exception) {
            throw AuthException.walletRoleAssignmentFailed();
        }

        return user;
    }

    private int toBlockchainRole(User.RoleType roleType) {
        return switch (roleType) {
            case DONOR -> 1;
            case BENEFICIARY -> 2;
            case STORE -> 3;
        };
    }
}
