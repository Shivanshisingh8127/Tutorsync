package com.tutorsync.booking.kafka;

import com.tutorsync.booking.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventListener {

    private final BookingService bookingService;

    @KafkaListener(topics = "payment.completed", groupId = "booking-service-group")
    public void onPaymentCompleted(String bookingIdPayload) {
        try {
            UUID bookingId = UUID.fromString(bookingIdPayload.trim());
            log.info("Received payment.completed for booking {}", bookingId);
            bookingService.confirmBooking(bookingId);
        } catch (Exception ex) {
            log.error("Failed to process payment.completed event '{}': {}", bookingIdPayload, ex.getMessage());
        }
    }
}
