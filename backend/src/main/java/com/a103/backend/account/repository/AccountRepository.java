package com.a103.backend.account.repository;

import com.a103.backend.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    @Query("select coalesce(max(a.accountId), 0) + 1 from Account a")
    Integer getNextAccountId();

    @Query("SELECT a.walletAddress FROM Account a WHERE a.accountId = :accountId")
    String findWalletAddressById(@Param("accountId") Integer accountId);
}
