
package com.queueless.owner;

import com.queueless.queue.QueueEntry;
import com.queueless.queue.QueueRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/owner")
@CrossOrigin(origins = "*")
public class OwnerController {

    private final QueueRepository queueRepository;

    public OwnerController(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
    }

    @GetMapping("/verify/{queueId}")
    public Map<String, Object> verifyTicket(@PathVariable Long queueId) {

        QueueEntry entry = queueRepository.findById(queueId)
                .orElseThrow(() ->
                        new RuntimeException("Ticket not found"));

        return Map.of(
                "message", "Ticket verified successfully",
                "tokenNumber", entry.getTokenNumber(),
                "customerName", entry.getCustomer().getFullName(),
                "serviceName", entry.getBusinessService().getServiceName(),
                "status", entry.getStatus(),
                "estimatedWaitMinutes",
                entry.getEstimatedWaitMinutes()
        );
    }
}
