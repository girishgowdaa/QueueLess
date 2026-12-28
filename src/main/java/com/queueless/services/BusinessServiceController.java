
package com.queueless.services;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/services")
@CrossOrigin(origins = "*")
public class BusinessServiceController {

    private final BusinessServiceRepository serviceRepository;

    public BusinessServiceController(
            BusinessServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    // Get all active services
    @GetMapping
    public List<BusinessService> getAllServices() {
        return serviceRepository.findByActiveTrue();
    }

    // Get services for a particular business
    @GetMapping("/business/{businessId}")
    public List<BusinessService> getServicesByBusiness(
            @PathVariable Long businessId) {

        return serviceRepository.findByBusinessIdAndActiveTrue(businessId);
    }
}
