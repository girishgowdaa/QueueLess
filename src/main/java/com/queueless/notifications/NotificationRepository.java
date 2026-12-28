package com.queueless.notifications;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // Get all notifications for a customer
    List<Notification> findByCustomer_IdOrderByCreatedAtDesc(
            Long customerId
    );

    // Count unread notifications
    long countByCustomer_IdAndIsReadFalse(
            Long customerId
    );
}