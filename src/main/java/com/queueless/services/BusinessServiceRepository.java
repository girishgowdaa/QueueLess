package com.queueless.services;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BusinessServiceRepository
        extends JpaRepository<BusinessService, Long> {

    List<BusinessService> findByBusinessIdAndActiveTrue(Long businessId);

    List<BusinessService> findByActiveTrue();
}