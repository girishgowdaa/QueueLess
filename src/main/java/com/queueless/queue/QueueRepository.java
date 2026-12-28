
package com.queueless.queue;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.time.LocalDateTime;

public interface QueueRepository extends JpaRepository<QueueEntry, Long> {

    List<QueueEntry> findByBusinessServiceIdAndStatusOrderByJoinedAtAsc(
            Long serviceId, String status);

    List<QueueEntry> findByCustomerIdOrderByJoinedAtDesc(
            Long customerId);

    long countByBusinessServiceIdAndStatus(
            Long serviceId, String status);

    List<QueueEntry> findByStatusOrderByJoinedAtAsc(String status);

    List<QueueEntry> findByBusinessServiceIdOrderByJoinedAtAsc(
            Long serviceId);

    List<QueueEntry> findByBusinessService_Business_IdAndJoinedAtGreaterThanEqualAndJoinedAtLessThan(
            Long businessId,
            LocalDateTime start,
            LocalDateTime end);
}
