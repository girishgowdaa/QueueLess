
package com.queueless.services;

import com.queueless.businesses.Business;
import com.queueless.businesses.BusinessRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/owner/services")
public class OwnerBusinessServiceController {

    private final BusinessServiceRepository serviceRepository;
    private final BusinessRepository businessRepository;

    public OwnerBusinessServiceController(
            BusinessServiceRepository serviceRepository,
            BusinessRepository businessRepository) {

        this.serviceRepository = serviceRepository;
        this.businessRepository = businessRepository;
    }

    // Get all services of a business, including inactive services
    @GetMapping("/business/{businessId}")
    public List<BusinessService> getBusinessServices(
            @PathVariable Long businessId) {

        return serviceRepository.findAll().stream()
                .filter(service ->
                        service.getBusiness() != null &&
                        service.getBusiness().getId().equals(businessId))
                .toList();
    }

    // Add a new service
    @PostMapping("/business/{businessId}")
    public ResponseEntity<?> addService(
            @PathVariable Long businessId,
            @RequestBody BusinessService request) {

        Business business = businessRepository.findById(businessId)
                .orElse(null);

        if (business == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Business not found"));
        }

        if (request.getServiceName() == null ||
                request.getServiceName().isBlank() ||
                request.getEstimatedDurationMinutes() <= 0 ||
                request.getPrice() < 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid service details"));
        }

        request.setBusiness(business);
        request.setActive(true);

        BusinessService saved = serviceRepository.save(request);

        return ResponseEntity.ok(saved);
    }

    // Edit an existing service
    @PutMapping("/{serviceId}")
    public ResponseEntity<?> updateService(
            @PathVariable Long serviceId,
            @RequestBody BusinessService request) {

        BusinessService existing = serviceRepository.findById(serviceId)
                .orElse(null);

        if (existing == null) {
            return ResponseEntity.notFound().build();
        }

        if (request.getServiceName() == null ||
                request.getServiceName().isBlank() ||
                request.getEstimatedDurationMinutes() <= 0 ||
                request.getPrice() < 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid service details"));
        }

        existing.setServiceName(request.getServiceName());
        existing.setDescription(request.getDescription());
        existing.setEstimatedDurationMinutes(
                request.getEstimatedDurationMinutes());
        existing.setPrice(request.getPrice());

        return ResponseEntity.ok(serviceRepository.save(existing));
    }

    // Activate or deactivate a service
    @PatchMapping("/{serviceId}/status")
    public ResponseEntity<?> changeServiceStatus(
            @PathVariable Long serviceId,
            @RequestParam boolean active) {

        BusinessService service = serviceRepository.findById(serviceId)
                .orElse(null);

        if (service == null) {
            return ResponseEntity.notFound().build();
        }

        service.setActive(active);

        return ResponseEntity.ok(serviceRepository.save(service));
    }

    // Delete service safely by deactivating it
    @DeleteMapping("/{serviceId}")
    public ResponseEntity<?> deleteService(
            @PathVariable Long serviceId) {

        BusinessService service = serviceRepository.findById(serviceId)
                .orElse(null);

        if (service == null) {
            return ResponseEntity.notFound().build();
        }

        // Preserve existing queue history
        service.setActive(false);
        serviceRepository.save(service);

        return ResponseEntity.ok(
                Map.of("message", "Service deactivated successfully"));
    }
}
