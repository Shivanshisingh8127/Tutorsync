package com.tutorsync.user.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.user.dto.SubjectResponse;
import com.tutorsync.user.service.TutorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@RequiredArgsConstructor
@Tag(name = "Subjects", description = "Platform subject catalog")
public class SubjectController {

    private final TutorService tutorService;

    @GetMapping
    @Operation(summary = "List all available subjects")
    public ResponseEntity<ApiResponse<List<SubjectResponse>>> listSubjects() {
        return ResponseEntity.ok(ApiResponse.ok(tutorService.listSubjects()));
    }
}
