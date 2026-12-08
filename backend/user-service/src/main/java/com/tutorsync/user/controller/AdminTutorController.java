package com.tutorsync.user.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.user.dto.TutorResponse;
import com.tutorsync.user.service.TutorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tutors")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Tutors", description = "Admin tutor approval and oversight")
public class AdminTutorController {

    private final TutorService tutorService;

    @GetMapping
    @Operation(summary = "List all tutors including unapproved")
    public ResponseEntity<ApiResponse<Page<TutorResponse>>> listAll(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(tutorService.listAllTutorsForAdmin(pageable)));
    }

    @PutMapping("/{id}/approve")
    @Operation(summary = "Approve or unapprove a tutor profile")
    public ResponseEntity<ApiResponse<TutorResponse>> approve(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean approved) {
        return ResponseEntity.ok(ApiResponse.ok(
                approved ? "Tutor approved" : "Tutor approval revoked",
                tutorService.setApproval(id, approved)));
    }
}
