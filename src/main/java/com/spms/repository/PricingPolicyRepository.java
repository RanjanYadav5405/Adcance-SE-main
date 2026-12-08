package com.spms.repository;

import com.spms.model.PricingPolicy;
import com.spms.model.spot.SpotType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PricingPolicyRepository extends JpaRepository<PricingPolicy, Long> {

    /** The newest active policy for a lot and spot type (Strategy context lookup). */
    Optional<PricingPolicy> findFirstByLotIdAndSpotTypeAndActiveTrueOrderByValidFromDesc(Long lotId, SpotType spotType);

    List<PricingPolicy> findByLotId(Long lotId);
}
