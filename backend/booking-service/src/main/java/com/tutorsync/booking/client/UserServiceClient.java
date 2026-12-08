package com.tutorsync.booking.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "user-service")
public interface UserServiceClient {

    @GetMapping("/api/tutors/internal/{userId}")
    TutorSummary getTutor(@PathVariable("userId") UUID userId);

    record TutorSummary(UUID id, UUID userId, String fullName, BigDecimal hourlyRate, boolean approved) {
    }
}
