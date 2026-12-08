package com.tutorsync.booking.service;

import com.tutorsync.booking.dto.AvailabilityRequest;
import com.tutorsync.booking.dto.AvailabilityResponse;
import com.tutorsync.booking.entity.TutorAvailabilityEntity;
import com.tutorsync.booking.repository.TutorAvailabilityRepository;
import com.tutorsync.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final TutorAvailabilityRepository availabilityRepository;

    @Transactional
    public AvailabilityResponse addSlot(UUID tutorUserId, AvailabilityRequest request) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException("End time must be after start time");
        }

        TutorAvailabilityEntity entity = availabilityRepository.save(TutorAvailabilityEntity.builder()
                .tutorId(tutorUserId)
                .dayOfWeek(request.getDayOfWeek())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .active(true)
                .build());

        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getTutorAvailability(UUID tutorId) {
        return availabilityRepository.findByTutorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(tutorId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void deleteSlot(UUID slotId, UUID tutorUserId) {
        availabilityRepository.deleteByIdAndTutorId(slotId, tutorUserId);
    }

    private AvailabilityResponse toResponse(TutorAvailabilityEntity e) {
        return AvailabilityResponse.builder()
                .id(e.getId())
                .tutorId(e.getTutorId())
                .dayOfWeek(e.getDayOfWeek())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .active(e.isActive())
                .build();
    }
}
