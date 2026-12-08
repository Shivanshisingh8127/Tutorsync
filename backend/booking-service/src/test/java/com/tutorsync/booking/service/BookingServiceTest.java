package com.tutorsync.booking.service;

import com.tutorsync.booking.client.UserServiceClient;
import com.tutorsync.booking.dto.BookingResponse;
import com.tutorsync.booking.dto.CreateBookingRequest;
import com.tutorsync.booking.entity.BookingEntity;
import com.tutorsync.booking.entity.BookingStatus;
import com.tutorsync.booking.repository.BookingRepository;
import com.tutorsync.booking.repository.NotificationRepository;
import com.tutorsync.booking.repository.TutorAvailabilityRepository;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.security.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TutorAvailabilityRepository availabilityRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserServiceClient userServiceClient;
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void createBooking_validSlot_calculatesTotalAmountAndSaves() {
        UUID studentId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(90, ChronoUnit.MINUTES);

        CreateBookingRequest req = new CreateBookingRequest();
        req.setTutorId(tutorId);
        req.setSubjectName("Mathematics");
        req.setStartAt(start);
        req.setEndAt(end);

        when(userServiceClient.getTutor(tutorId)).thenReturn(
                new UserServiceClient.TutorSummary(UUID.randomUUID(), tutorId, "Dr. Euler", new BigDecimal("40.00"), true));
        when(availabilityRepository.findByTutorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(tutorId))
                .thenReturn(List.of());
        when(bookingRepository.findOverlappingBookingsForTutor(any(), any(), any(), any()))
                .thenReturn(List.of());
        when(bookingRepository.save(any(BookingEntity.class))).thenAnswer(inv -> {
            BookingEntity b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        BookingResponse response = bookingService.createBooking(studentId, req);

        assertThat(response.getTotalAmount()).isEqualByComparingTo("60.00");
        assertThat(response.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void createBooking_overlappingTimeSlot_throwsConflict() {
        UUID studentId = UUID.randomUUID();
        UUID tutorId = UUID.randomUUID();
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.plus(60, ChronoUnit.MINUTES);

        CreateBookingRequest req = new CreateBookingRequest();
        req.setTutorId(tutorId);
        req.setSubjectName("Physics");
        req.setStartAt(start);
        req.setEndAt(end);

        when(userServiceClient.getTutor(tutorId)).thenReturn(
                new UserServiceClient.TutorSummary(UUID.randomUUID(), tutorId, "Dr. Feynman", new BigDecimal("50.00"), true));
        when(availabilityRepository.findByTutorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(tutorId))
                .thenReturn(List.of());
        when(bookingRepository.findOverlappingBookingsForTutor(any(), any(), any(), any()))
                .thenReturn(List.of(BookingEntity.builder().id(UUID.randomUUID()).build()));

        assertThatThrownBy(() -> bookingService.createBooking(studentId, req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cancelBooking_asStudent_setsStatusCancelled() {
        UUID studentId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingEntity booking = BookingEntity.builder()
                .id(bookingId)
                .studentId(studentId)
                .tutorId(UUID.randomUUID())
                .subjectName("Java")
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(BookingEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = bookingService.cancelBooking(bookingId, studentId, UserRole.STUDENT, null);
        assertThat(res.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }
}
