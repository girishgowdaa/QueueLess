package com.queueless.businesses;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    List<Business> findByBusinessType(String businessType);

    List<Business> findByActiveTrue();
}