package com.tutorsync.booking.service;

import com.tutorsync.booking.client.UserServiceClient;
import com.tutorsync.booking.dto.*;
import com.tutorsync.booking.entity.*;
import com.tutorsync.booking.repository.BookingRepository;
import com.tutorsync.booking.repository.NotificationRepository;
import com.tutorsync.booking.repository.TutorAvailabilityRepository;
import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;
    private final TutorAvailabilityRepository availabilityRepository;
    private final NotificationRepository notificationRepository;
    private final UserServiceClient userServiceClient;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Transactional
    public BookingResponse createBooking(UUID studentUserId, CreateBookingRequest request) {
        validateTimeRange(request.getStartAt(), request.getEndAt());

        UserServiceClient.TutorSummary tutor = fetchAndValidateTutor(request.getTutorId());
        if (tutor.userId().equals(studentUserId)) {
            throw new BusinessException("You cannot book a session with yourself");
        }

        ensureWithinTutorAvailability(tutor.userId(), request.getStartAt(), request.getEndAt());

        List<BookingEntity> conflicts = bookingRepository.findOverlappingBookingsForTutor(
                tutor.userId(), request.getStartAt(), request.getEndAt(), ACTIVE_STATUSES);
        if (!conflicts.isEmpty()) {
            throw new ConflictException("Tutor already has a booking during the requested time slot");
        }

        long minutes = Duration.between(request.getStartAt(), request.getEndAt()).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal totalAmount = tutor.hourlyRate().multiply(hours).setScale(2, RoundingMode.HALF_UP);

        BookingEntity booking = bookingRepository.save(BookingEntity.builder()
                .studentId(studentUserId)
                .tutorId(tutor.userId())
                .subjectName(request.getSubjectName().trim())
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .hourlyRate(tutor.hourlyRate())
                .totalAmount(totalAmount)
                .status(BookingStatus.PENDING_PAYMENT)
                .notes(request.getNotes())
                .build());

        createNotification(tutor.userId(), "New Booking Request",
                "A student booked " + booking.getSubjectName() + " starting at " + booking.getStartAt(),
                "BOOKING_CREATED");
        publishEvent("booking.created", booking.getId().toString());

        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(UUID userId, UserRole role, Pageable pageable) {
        if (role == UserRole.ADMIN) {
            return bookingRepository.findAll(pageable).map(this::toResponse);
        }
        Page<BookingEntity> page = (role == UserRole.TUTOR)
                ? bookingRepository.findByTutorIdOrderByStartAtDesc(userId, pageable)
                : bookingRepository.findByStudentIdOrderByStartAtDesc(userId, pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(UUID bookingId, UUID requesterId, UserRole role) {
        BookingEntity booking = findBooking(bookingId);
        verifyAccess(booking, requesterId, role);
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingInternal(UUID bookingId) {
        return toResponse(findBooking(bookingId));
    }

    @Transactional
    public BookingResponse rescheduleBooking(
            UUID bookingId, UUID requesterId, UserRole role, RescheduleBookingRequest request) {
        validateTimeRange(request.getStartAt(), request.getEndAt());
        BookingEntity booking = findBooking(bookingId);
        verifyAccess(booking, requesterId, role);

        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException("Cannot reschedule a " + booking.getStatus() + " booking");
        }

        ensureWithinTutorAvailability(booking.getTutorId(), request.getStartAt(), request.getEndAt());

        boolean conflict = bookingRepository.existsOverlappingExcludingBooking(
                booking.getTutorId(), booking.getId(), request.getStartAt(), request.getEndAt(), ACTIVE_STATUSES);
        if (conflict) {
            throw new ConflictException("Requested reschedule time conflicts with another booking");
        }

        booking.setStartAt(request.getStartAt());
        booking.setEndAt(request.getEndAt());
        BookingEntity saved = bookingRepository.save(booking);

        createNotification(booking.getStudentId(), "Booking Rescheduled",
                "Your session for " + booking.getSubjectName() + " was moved to " + saved.getStartAt(),
                "BOOKING_RESCHEDULED");
        createNotification(booking.getTutorId(), "Booking Rescheduled",
                "Your session for " + booking.getSubjectName() + " was moved to " + saved.getStartAt(),
                "BOOKING_RESCHEDULED");

        return toResponse(saved);
    }

    @Transactional
    public BookingResponse cancelBooking(
            UUID bookingId, UUID requesterId, UserRole role, CancelBookingRequest request) {
        BookingEntity booking = findBooking(bookingId);
        verifyAccess(booking, requesterId, role);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("Booking is already cancelled");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException("Completed bookings cannot be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(request != null ? request.getReason() : null);
        BookingEntity saved = bookingRepository.save(booking);

        createNotification(booking.getStudentId(), "Booking Cancelled",
                "Booking for " + booking.getSubjectName() + " has been cancelled.",
                "BOOKING_CANCELLED");
        createNotification(booking.getTutorId(), "Booking Cancelled",
                "Booking for " + booking.getSubjectName() + " has been cancelled.",
                "BOOKING_CANCELLED");
        publishEvent("booking.cancelled", booking.getId().toString());

        return toResponse(saved);
    }

    @Transactional
    public void confirmBooking(UUID bookingId) {
        BookingEntity booking = findBooking(bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Cannot confirm a cancelled booking");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        createNotification(booking.getStudentId(), "Booking Confirmed",
                "Payment verified. Your session for " + booking.getSubjectName() + " is confirmed!",
                "BOOKING_CONFIRMED");
        createNotification(booking.getTutorId(), "Booking Confirmed",
                "A student confirmed a session for " + booking.getSubjectName() + ".",
                "BOOKING_CONFIRMED");
    }

    @Transactional
    public void completeBooking(UUID bookingId) {
        BookingEntity booking = findBooking(bookingId);
        booking.setStatus(BookingStatus.COMPLETED);
        bookingRepository.save(booking);
    }

    private UserServiceClient.TutorSummary fetchAndValidateTutor(UUID tutorId) {
        UserServiceClient.TutorSummary tutor = userServiceClient.getTutor(tutorId);
        if (tutor == null || !tutor.approved()) {
            throw new BusinessException("Selected tutor is not approved for bookings yet");
        }
        return tutor;
    }

    private void validateTimeRange(Instant startAt, Instant endAt) {
        if (!endAt.isAfter(startAt)) {
            throw new BusinessException("Booking end time must be after start time");
        }
        long minutes = Duration.between(startAt, endAt).toMinutes();
        if (minutes < 30 || minutes > 240) {
            throw new BusinessException("Session duration must be between 30 and 240 minutes");
        }
    }

    private void ensureWithinTutorAvailability(UUID tutorUserId, Instant startAt, Instant endAt) {
        List<TutorAvailabilityEntity> allSlots =
                availabilityRepository.findByTutorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(tutorUserId);
        if (allSlots.isEmpty()) {
            return; // Allow booking if tutor has not restricted availability windows yet
        }

        ZonedDateTime startUtc = startAt.atZone(ZoneOffset.UTC);
        ZonedDateTime endUtc = endAt.atZone(ZoneOffset.UTC);
        int dayOfWeek = startUtc.getDayOfWeek().getValue();

        boolean matches = availabilityRepository
                .findByTutorIdAndDayOfWeekAndActiveTrue(tutorUserId, dayOfWeek)
                .stream()
                .anyMatch(slot ->
                        !startUtc.toLocalTime().isBefore(slot.getStartTime())
                                && !endUtc.toLocalTime().isAfter(slot.getEndTime()));

        if (!matches) {
            throw new BusinessException("Tutor is not available during the selected time slot (UTC)");
        }
    }

    private BookingEntity findBooking(UUID bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
    }

    private void verifyAccess(BookingEntity booking, UUID requesterId, UserRole role) {
        if (role == UserRole.ADMIN) {
            return;
        }
        if (!booking.getStudentId().equals(requesterId) && !booking.getTutorId().equals(requesterId)) {
            throw new ForbiddenException("You do not have permission to access this booking");
        }
    }

    private void createNotification(UUID userId, String title, String message, String type) {
        notificationRepository.save(NotificationEntity.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .type(type)
                .build());
    }

    private void publishEvent(String topic, String payload) {
        try {
            kafkaTemplate.send(topic, payload);
        } catch (Exception ex) {
            log.warn("Kafka event {} could not be published (non-fatal): {}", topic, ex.getMessage());
        }
    }

    private BookingResponse toResponse(BookingEntity b) {
        return BookingResponse.builder()
                .id(b.getId())
                .studentId(b.getStudentId())
                .tutorId(b.getTutorId())
                .subjectName(b.getSubjectName())
                .startAt(b.getStartAt())
                .endAt(b.getEndAt())
                .hourlyRate(b.getHourlyRate())
                .totalAmount(b.getTotalAmount())
                .status(b.getStatus())
                .notes(b.getNotes())
                .cancellationReason(b.getCancellationReason())
                .createdAt(b.getCreatedAt())
                .build();
    }
}
