package com.tutorsync.booking.repository;

import com.tutorsync.booking.entity.TutorAvailabilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TutorAvailabilityRepository extends JpaRepository<TutorAvailabilityEntity, UUID> {
    List<TutorAvailabilityEntity> findByTutorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(UUID tutorId);
    List<TutorAvailabilityEntity> findByTutorIdAndDayOfWeekAndActiveTrue(UUID tutorId, Integer dayOfWeek);
    void deleteByIdAndTutorId(UUID id, UUID tutorId);
}
