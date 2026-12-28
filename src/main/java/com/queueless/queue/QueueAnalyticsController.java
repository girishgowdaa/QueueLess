
package com.queueless.queue;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/owner/analytics")
public class QueueAnalyticsController {

    private final QueueRepository queueRepository;

    public QueueAnalyticsController(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
    }

    @GetMapping("/{businessId}")
    public ResponseEntity<?> getAnalytics(
            @PathVariable Long businessId) {

        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        List<QueueEntry> todayEntries =
            queueRepository
                .findByBusinessService_Business_IdAndJoinedAtGreaterThanEqualAndJoinedAtLessThan(
                    businessId, start, end);

        long total = todayEntries.size();

        long waiting = todayEntries.stream()
            .filter(q -> "WAITING".equalsIgnoreCase(q.getStatus()))
            .count();

        long serving = todayEntries.stream()
            .filter(q -> "SERVING".equalsIgnoreCase(q.getStatus()))
            .count();

        long completed = todayEntries.stream()
            .filter(q -> "COMPLETED".equalsIgnoreCase(q.getStatus()))
            .count();

        long skipped = todayEntries.stream()
            .filter(q -> "SKIPPED".equalsIgnoreCase(q.getStatus()))
            .count();

        double averageWait = todayEntries.stream()
            .filter(q -> "COMPLETED".equalsIgnoreCase(q.getStatus()))
            .mapToInt(QueueEntry::getEstimatedWaitMinutes)
            .average()
            .orElse(0);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalCustomers", total);
        result.put("waitingCustomers", waiting);
        result.put("servingCustomers", serving);
        result.put("completedCustomers", completed);
        result.put("skippedCustomers", skipped);
        result.put("averageWaitMinutes", Math.round(averageWait));

        return ResponseEntity.ok(result);
    }
}
