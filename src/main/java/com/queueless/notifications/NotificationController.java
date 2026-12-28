
package com.queueless.notifications;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(
            NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Get all notifications for a customer
    @GetMapping("/customer/{customerId}")
    public List<Map<String, Object>> getNotifications(
            @PathVariable Long customerId) {

        return notificationRepository
                .findByCustomer_IdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(notification -> Map.<String, Object>of(
                        "id", notification.getId(),
                        "message", notification.getMessage(),
                        "type", notification.getType() == null
                                ? "GENERAL" : notification.getType(),
                        "read", notification.isRead(),
                        "createdAt", notification.getCreatedAt()
                ))
                .collect(Collectors.toList());
    }

    // Get unread notification count
    @GetMapping("/customer/{customerId}/unread-count")
    public Map<String, Long> getUnreadCount(
            @PathVariable Long customerId) {

        long count = notificationRepository
                .countByCustomer_IdAndIsReadFalse(customerId);

        return Map.of("unreadCount", count);
    }

    // Mark a notification as read
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<?> markAsRead(
            @PathVariable Long notificationId,
            @RequestParam Long customerId) {

        return notificationRepository.findById(notificationId)
                .filter(notification ->
                        notification.getCustomer().getId()
                                .equals(customerId))
                .map(notification -> {
                    notification.setRead(true);
                    notificationRepository.save(notification);

                    return ResponseEntity.ok(
                            Map.of("message",
                                    "Notification marked as read")
                    );
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
