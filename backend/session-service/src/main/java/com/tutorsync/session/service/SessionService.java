package com.tutorsync.session.service;

import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.session.client.BookingClient;
import com.tutorsync.session.dto.RecordingResponse;
import com.tutorsync.session.dto.SessionResponse;
import com.tutorsync.session.entity.SessionRecordingEntity;
import com.tutorsync.session.entity.SessionStatus;
import com.tutorsync.session.entity.TutoringSessionEntity;
import com.tutorsync.session.repository.SessionRecordingRepository;
import com.tutorsync.session.repository.TutoringSessionRepository;
import com.tutorsync.session.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private final TutoringSessionRepository sessionRepository;
    private final SessionRecordingRepository recordingRepository;
    private final BookingClient bookingClient;
    private final StorageService storageService;

    @Transactional
    public SessionResponse createOrGetSession(UUID bookingId, UUID requesterId, UserRole role) {
        BookingClient.BookingSummary booking = bookingClient.getBooking(bookingId);
        if ("CANCELLED".equalsIgnoreCase(booking.status())) {
            throw new ForbiddenException("Cannot create or join a session for a cancelled booking");
        }
        if (role != UserRole.ADMIN
                && !booking.studentId().equals(requesterId)
                && !booking.tutorId().equals(requesterId)) {
            throw new ForbiddenException("You are not a participant of this booking");
        }

        TutoringSessionEntity session = sessionRepository.findByBookingId(bookingId)
                .orElseGet(() -> sessionRepository.save(TutoringSessionEntity.builder()
                        .bookingId(bookingId)
                        .studentId(booking.studentId())
                        .tutorId(booking.tutorId())
                        .roomCode("room-" + UUID.randomUUID().toString().substring(0, 8))
                        .status(SessionStatus.SCHEDULED)
                        .build()));

        return toResponse(session);
    }

    @Transactional(readOnly = true)
    public SessionResponse getSession(UUID sessionId, UUID requesterId, UserRole role) {
        TutoringSessionEntity session = findSession(sessionId);
        verifyParticipant(session, requesterId, role);

        BookingClient.BookingSummary booking = bookingClient.getBooking(session.getBookingId());
        if ("CANCELLED".equalsIgnoreCase(booking.status())) {
            throw new ForbiddenException("Cannot join a session whose booking was cancelled");
        }
        return toResponse(session);
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> mySessions(UUID userId, Pageable pageable) {
        return sessionRepository.findByStudentIdOrTutorIdOrderByCreatedAtDesc(userId, userId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public SessionResponse startSession(UUID sessionId, UUID tutorUserId) {
        TutoringSessionEntity session = findSession(sessionId);
        if (!session.getTutorId().equals(tutorUserId)) {
            throw new ForbiddenException("Only the assigned tutor can start the session");
        }
        BookingClient.BookingSummary booking = bookingClient.getBooking(session.getBookingId());
        if (!"CONFIRMED".equalsIgnoreCase(booking.status())) {
            throw new ForbiddenException("Booking must be CONFIRMED before starting the session");
        }
        if (session.getStatus() == SessionStatus.ENDED) {
            throw new BusinessException("Session has already ended");
        }

        session.setStatus(SessionStatus.LIVE);
        if (session.getStartedAt() == null) {
            session.setStartedAt(Instant.now());
        }
        return toResponse(sessionRepository.save(session));
    }

    @Transactional
    public SessionResponse endSession(UUID sessionId, UUID tutorUserId) {
        TutoringSessionEntity session = findSession(sessionId);
        if (!session.getTutorId().equals(tutorUserId)) {
            throw new ForbiddenException("Only the assigned tutor can end the session");
        }
        if (session.getStatus() == SessionStatus.ENDED) {
            throw new BusinessException("Session has already ended");
        }

        Instant now = Instant.now();
        session.setStatus(SessionStatus.ENDED);
        session.setEndedAt(now);
        if (session.getStartedAt() != null) {
            session.setDurationSeconds(Duration.between(session.getStartedAt(), now).getSeconds());
        } else {
            session.setDurationSeconds(0L);
        }

        TutoringSessionEntity saved = sessionRepository.save(session);
        try {
            bookingClient.completeBooking(session.getBookingId());
        } catch (Exception ex) {
            log.warn("Could not mark booking {} completed: {}", session.getBookingId(), ex.getMessage());
        }
        return toResponse(saved);
    }

    @Transactional
    public RecordingResponse uploadRecording(UUID sessionId, UUID uploaderId, UserRole role, MultipartFile file) {
        TutoringSessionEntity session = findSession(sessionId);
        verifyParticipant(session, uploaderId, role);

        String safeName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "recording.webm";
        String key = "recordings/" + sessionId + "/" + UUID.randomUUID() + "-" + safeName;
        storageService.upload(key, file);

        SessionRecordingEntity saved = recordingRepository.save(SessionRecordingEntity.builder()
                .session(session)
                .storageKey(key)
                .storageProvider(storageService.providerName())
                .fileName(safeName)
                .contentType(file.getContentType() != null ? file.getContentType() : "video/webm")
                .fileSizeBytes(file.getSize())
                .uploadedBy(uploaderId)
                .build());

        return toRecordingResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RecordingResponse> listRecordings(UUID sessionId, UUID requesterId, UserRole role) {
        TutoringSessionEntity session = findSession(sessionId);
        verifyParticipant(session, requesterId, role);
        return recordingRepository.findBySessionIdOrderByCreatedAtDesc(sessionId).stream()
                .map(this::toRecordingResponse)
                .toList();
    }

    private TutoringSessionEntity findSession(UUID sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
    }

    private void verifyParticipant(TutoringSessionEntity session, UUID userId, UserRole role) {
        if (role == UserRole.ADMIN) {
            return;
        }
        if (!session.getStudentId().equals(userId) && !session.getTutorId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this tutoring session");
        }
    }

    private SessionResponse toResponse(TutoringSessionEntity s) {
        return SessionResponse.builder()
                .id(s.getId())
                .bookingId(s.getBookingId())
                .studentId(s.getStudentId())
                .tutorId(s.getTutorId())
                .roomCode(s.getRoomCode())
                .status(s.getStatus())
                .startedAt(s.getStartedAt())
                .endedAt(s.getEndedAt())
                .durationSeconds(s.getDurationSeconds())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private RecordingResponse toRecordingResponse(SessionRecordingEntity r) {
        return RecordingResponse.builder()
                .id(r.getId())
                .sessionId(r.getSession().getId())
                .fileName(r.getFileName())
                .contentType(r.getContentType())
                .fileSizeBytes(r.getFileSizeBytes())
                .storageProvider(r.getStorageProvider())
                .accessUrl(storageService.generateAccessUrl(r.getStorageKey()))
                .createdAt(r.getCreatedAt())
                .build();
    }
}
