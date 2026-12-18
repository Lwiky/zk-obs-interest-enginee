package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.InterestTierEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterestTierRepository extends JpaRepository<InterestTierEntity, UUID> {

    List<InterestTierEntity> findBySchemeIdAndVersionNoOrderByTierIndex(String schemeId, Integer versionNo);
}
