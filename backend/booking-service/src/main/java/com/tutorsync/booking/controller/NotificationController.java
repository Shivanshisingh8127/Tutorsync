package com.tutorsync.booking.controller;

import com.tutorsync.booking.entity.NotificationEntity;
import com.tutorsync.booking.repository.NotificationRepository;
import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.SecurityConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User booking and session notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    @GetMapping("/my")
    @Operation(summary = "List notifications for current user")
    public ResponseEntity<ApiResponse<Page<NotificationEntity>>> myNotifications(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId) {
        NotificationEntity n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (!n.getUserId().equals(userId)) {
            throw new ForbiddenException("Cannot modify another user's notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
        return ResponseEntity.ok(ApiResponse.message("Notification marked as read"));
    }
}
