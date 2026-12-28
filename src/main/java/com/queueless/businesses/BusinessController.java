package com.queueless.businesses;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api/businesses")
@CrossOrigin(origins = "*")
public class BusinessController {

    private final BusinessRepository businessRepository;

    public BusinessController(BusinessRepository businessRepository) {
        this.businessRepository = businessRepository;
    }

    // Get all active businesses
    @GetMapping
    public List<Business> getAllBusinesses() {
        return businessRepository.findByActiveTrue();
    }

    // Get businesses by type
    @GetMapping("/type/{businessType}")
    public List<Business> getBusinessesByType(
            @PathVariable String businessType) {

        return businessRepository.findByBusinessType(businessType);
    }

    // Add a new business
    @PostMapping
    public ResponseEntity<Business> addBusiness(
            @RequestBody Business business) {

        Business savedBusiness = businessRepository.save(business);

        return ResponseEntity.ok(savedBusiness);
    }
}