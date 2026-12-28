
package com.queueless.queue;

import com.queueless.ai.AiPredictionService;
import com.queueless.customers.Customer;
import com.queueless.customers.CustomerRepository;
import com.queueless.services.BusinessService;
import com.queueless.services.BusinessServiceRepository;
import com.queueless.notifications.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/queue")
@CrossOrigin(origins = "*")
public class QueueController {

    private final QueueRepository queueRepository;
    private final CustomerRepository customerRepository;
    private final BusinessServiceRepository serviceRepository;
    private final AiPredictionService aiPredictionService;
    private final NotificationService notificationService;

    public QueueController(
            QueueRepository queueRepository,
            CustomerRepository customerRepository,
            BusinessServiceRepository serviceRepository,
            AiPredictionService aiPredictionService,
            NotificationService notificationService) {

        this.queueRepository = queueRepository;
        this.customerRepository = customerRepository;
        this.serviceRepository = serviceRepository;
        this.aiPredictionService = aiPredictionService;
        this.notificationService = notificationService;
    }

    // AI: Predict waiting time
    private int predictWaitTime(int peopleAhead, int serviceDuration) {

        int busyLevel;

        if (peopleAhead <= 3) {
            busyLevel = 1;
        } else if (peopleAhead <= 8) {
            busyLevel = 2;
        } else {
            busyLevel = 3;
        }

        try {
            Map<String, Object> prediction =
                    aiPredictionService.predictWaitingTime(
                            peopleAhead,
                            serviceDuration,
                            busyLevel
                    );

            Object predictedValue =
                    prediction.get("predicted_wait_minutes");

            if (predictedValue instanceof Number) {
                return Math.max(0,
                        (int) Math.round(
                                ((Number) predictedValue).doubleValue()
                        ));
            }

        } catch (Exception e) {
            System.err.println(
                    "AI prediction unavailable. Using basic estimate: "
                    + e.getMessage()
            );
        }

        return peopleAhead * serviceDuration;
    }

    // AI: Automatically update predictions for waiting customers
    private void updateQueuePredictions(Long serviceId) {

        List<QueueEntry> waitingEntries =
                queueRepository
                .findByBusinessServiceIdAndStatusOrderByJoinedAtAsc(
                        serviceId, "WAITING"
                );

        if (waitingEntries.isEmpty()) {
            return;
        }

        int serviceDuration =
                waitingEntries.get(0)
                .getBusinessService()
                .getEstimatedDurationMinutes();

        for (int i = 0; i < waitingEntries.size(); i++) {

            QueueEntry entry = waitingEntries.get(i);

            int peopleAhead = i;

            int predictedWait = predictWaitTime(
                    peopleAhead,
                    serviceDuration
            );

            entry.setEstimatedWaitMinutes(predictedWait);
        }

        queueRepository.saveAll(waitingEntries);
    }

    // CUSTOMER: Join a queue
    @PostMapping("/join")
    public ResponseEntity<?> joinQueue(
            @RequestBody Map<String, Long> request) {

        Long customerId = request.get("customerId");
        Long serviceId = request.get("serviceId");

        if (customerId == null || serviceId == null) {
            return ResponseEntity.badRequest()
                    .body("Customer ID and Service ID are required.");
        }

        Customer customer = customerRepository.findById(customerId)
                .orElse(null);

        if (customer == null) {
            return ResponseEntity.badRequest()
                    .body("Customer not found.");
        }

        BusinessService service = serviceRepository.findById(serviceId)
                .orElse(null);

        if (service == null || !service.isActive()) {
            return ResponseEntity.badRequest()
                    .body("Service not found or inactive.");
        }

        long waitingCount =
                queueRepository.countByBusinessServiceIdAndStatus(
                        serviceId, "WAITING");

        QueueEntry entry = new QueueEntry();

        entry.setTokenNumber("PENDING");
        entry.setCustomer(customer);
        entry.setBusinessService(service);
        entry.setStatus("WAITING");
        entry.setEstimatedWaitMinutes(0);

        QueueEntry savedEntry = queueRepository.save(entry);

        String tokenNumber = String.format(
                "QL-%06d", savedEntry.getId());

        savedEntry.setTokenNumber(tokenNumber);
        queueRepository.save(savedEntry);

        updateQueuePredictions(serviceId);

        notificationService.sendNotification(
                customer,
                "Your queue ticket " + tokenNumber
                        + " has been confirmed for "
                        + service.getServiceName() + ".",
                "QUEUE_JOINED"
        );

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Queue joined successfully!");
        response.put("queueId", savedEntry.getId());
        response.put("tokenNumber", tokenNumber);
        response.put("customerName", customer.getFullName());
        response.put("serviceName", service.getServiceName());
        response.put("queuePosition", waitingCount + 1);
        response.put("estimatedWaitMinutes",
                savedEntry.getEstimatedWaitMinutes());
        response.put("predictionType", "AI");
        response.put("status", savedEntry.getStatus());

        return ResponseEntity.ok(response);
    }

    // OWNER: View queue for a selected service
    @GetMapping("/owner/service/{serviceId}")
    public ResponseEntity<?> getServiceQueue(
            @PathVariable Long serviceId) {

        if (!serviceRepository.existsById(serviceId)) {
            return ResponseEntity.badRequest()
                    .body("Service not found.");
        }

        List<QueueEntry> entries =
                queueRepository
                .findByBusinessServiceIdOrderByJoinedAtAsc(serviceId);

        return ResponseEntity.ok(entries);
    }

    // OWNER: Update customer queue status
    @PutMapping("/owner/{queueId}/status")
    public ResponseEntity<?> updateQueueStatus(
            @PathVariable Long queueId,
            @RequestBody Map<String, String> request) {

        String newStatus = request.get("status");

        if (newStatus == null) {
            return ResponseEntity.badRequest()
                    .body("Status is required.");
        }

        newStatus = newStatus.trim().toUpperCase();

        Set<String> allowedStatuses = Set.of(
                "WAITING", "SERVING", "COMPLETED", "SKIPPED"
        );

        if (!allowedStatuses.contains(newStatus)) {
            return ResponseEntity.badRequest()
                    .body("Invalid queue status.");
        }

        QueueEntry entry = queueRepository.findById(queueId)
                .orElse(null);

        if (entry == null) {
            return ResponseEntity.badRequest()
                    .body("Queue entry not found.");
        }

        String previousStatus = entry.getStatus();

        entry.setStatus(newStatus);
        queueRepository.save(entry);

        Long serviceId = entry.getBusinessService().getId();

        updateQueuePredictions(serviceId);

        if (!newStatus.equalsIgnoreCase(previousStatus)) {

            Customer customer = entry.getCustomer();

            if ("SERVING".equals(newStatus)) {

                notificationService.sendNotification(
                        customer,
                        "It's your turn! Please proceed to the service counter.",
                        "QUEUE_TURN"
                );

            } else if ("COMPLETED".equals(newStatus)) {

                notificationService.sendNotification(
                        customer,
                        "Your service has been completed. Thank you for using QueueLess!",
                        "QUEUE_COMPLETED"
                );

            } else if ("SKIPPED".equals(newStatus)) {

                notificationService.sendNotification(
                        customer,
                        "Your queue ticket was skipped. Please contact the business.",
                        "QUEUE_SKIPPED"
                );
            }
        }

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Queue status updated successfully!");
        response.put("queueId", entry.getId());
        response.put("tokenNumber", entry.getTokenNumber());
        response.put("status", entry.getStatus());

        return ResponseEntity.ok(response);
    }

    // CUSTOMER: Cancel a waiting queue ticket
    @PutMapping("/customer/{queueId}/cancel")
    public ResponseEntity<?> cancelQueue(
            @PathVariable Long queueId,
            @RequestParam Long customerId) {

        QueueEntry entry = queueRepository.findById(queueId)
                .orElse(null);

        if (entry == null) {
            return ResponseEntity.badRequest()
                    .body("Queue ticket not found.");
        }

        if (entry.getCustomer() == null ||
                !entry.getCustomer().getId().equals(customerId)) {

            return ResponseEntity.status(403)
                    .body("You are not authorized to cancel this ticket.");
        }

        if (!"WAITING".equalsIgnoreCase(entry.getStatus())) {
            return ResponseEntity.badRequest()
                    .body("Only waiting tickets can be cancelled.");
        }

        entry.setStatus("CANCELLED");
        queueRepository.save(entry);

        Long serviceId = entry.getBusinessService().getId();

        updateQueuePredictions(serviceId);

        notificationService.sendNotification(
                entry.getCustomer(),
                "Your queue ticket " + entry.getTokenNumber()
                        + " has been cancelled successfully.",
                "QUEUE_CANCELLED"
        );

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Queue ticket cancelled successfully!");
        response.put("queueId", entry.getId());
        response.put("tokenNumber", entry.getTokenNumber());
        response.put("status", entry.getStatus());

        return ResponseEntity.ok(response);
    }

    // CUSTOMER: View live queue status with AI prediction
    @GetMapping("/customer/{queueId}")
    public ResponseEntity<?> getCustomerQueueStatus(
            @PathVariable Long queueId,
            @RequestParam Long customerId) {

        QueueEntry entry = queueRepository.findById(queueId)
                .orElse(null);

        if (entry == null) {
            return ResponseEntity.badRequest()
                    .body("Queue ticket not found.");
        }

        if (entry.getCustomer() == null ||
                !entry.getCustomer().getId().equals(customerId)) {

            return ResponseEntity.status(403)
                    .body("You are not authorized to view this ticket.");
        }

        String status = entry.getStatus();
        int position = 0;
        int waitTime = 0;

        if ("WAITING".equals(status)) {

            List<QueueEntry> waitingEntries =
                    queueRepository
                    .findByBusinessServiceIdAndStatusOrderByJoinedAtAsc(
                            entry.getBusinessService().getId(),
                            "WAITING"
                    );

            for (int i = 0; i < waitingEntries.size(); i++) {

                if (waitingEntries.get(i).getId().equals(queueId)) {
                    position = i + 1;
                    break;
                }
            }

            int peopleAhead = Math.max(0, position - 1);

            waitTime = predictWaitTime(
                    peopleAhead,
                    entry.getBusinessService()
                            .getEstimatedDurationMinutes()
            );
        }

        Map<String, Object> response = new HashMap<>();

        response.put("queueId", entry.getId());
        response.put("tokenNumber", entry.getTokenNumber());
        response.put("customerName",
                entry.getCustomer().getFullName());
        response.put("serviceName",
                entry.getBusinessService().getServiceName());
        response.put("status", status);
        response.put("queuePosition", position);
        response.put("estimatedWaitMinutes", waitTime);
        response.put("predictionType", "AI");

        return ResponseEntity.ok(response);
    }
}
