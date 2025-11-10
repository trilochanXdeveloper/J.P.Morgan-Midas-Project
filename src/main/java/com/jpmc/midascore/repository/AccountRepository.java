package com.jpmc.midascore.repository;

import com.jpmc.midascore.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account,Long> {
}
