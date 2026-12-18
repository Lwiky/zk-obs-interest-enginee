package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.AccountInterestProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountInterestProfileRepository extends JpaRepository<AccountInterestProfileEntity, String> {
}
