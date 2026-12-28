
package com.queueless.notifications;

import com.queueless.customers.Customer;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(
            NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Create and save a customer notification
    public void sendNotification(
            Customer customer,
            String message,
            String type) {

        Notification notification =
                new Notification(message, type, customer);

        notificationRepository.save(notification);
    }
}
