package com.finflow.account.query;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AccountViewRepository extends JpaRepository<AccountView, UUID> {
}
