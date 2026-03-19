package com.a103.backend.account.repository;

import com.a103.backend.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    @Query("select coalesce(max(a.accountId), 0) + 1 from Account a")
    Integer getNextAccountId();
}
