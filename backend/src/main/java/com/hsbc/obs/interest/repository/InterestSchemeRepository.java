package com.hsbc.obs.interest.repository;

import com.hsbc.obs.interest.domain.entity.InterestSchemeEntity;
import com.hsbc.obs.interest.domain.entity.SchemeKey;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterestSchemeRepository extends JpaRepository<InterestSchemeEntity, SchemeKey> {

    List<InterestSchemeEntity> findBySchemeIdAndEffectiveFromLessThanEqualOrderByVersionNoDesc(
            String schemeId, LocalDate effectiveFrom);
}
