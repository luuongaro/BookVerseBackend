package com.grupo3.BookVerse.features.storyReport.controller;

import com.grupo3.BookVerse.features.storyReport.dtos.StoryReportCreateRequestDto;
import com.grupo3.BookVerse.features.storyReport.dtos.StoryReportModerationRequestDto;
import com.grupo3.BookVerse.features.storyReport.dtos.StoryReportResponseDto;
import com.grupo3.BookVerse.features.storyReport.services.StoryReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/story-reports")
@RequiredArgsConstructor
@Tag(
        name = "Story Reports",
        description = "Endpoints for reporting stories and moderating story reports"
)
public class StoryReportController {

    private final StoryReportService storyReportService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    @Operation(
            summary = "Get all story reports",
            description = "Retrieves all story reports. Accessible only to moderators and administrators.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Story reports retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content)
    })
    public ResponseEntity<List<StoryReportResponseDto>> getAllReports() {
        return ResponseEntity.ok(storyReportService.getAllReports());
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    @Operation(
            summary = "Get pending story reports",
            description = "Retrieves pending story reports awaiting moderation.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pending reports retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content)
    })
    public ResponseEntity<List<StoryReportResponseDto>> getPendingReports() {
        return ResponseEntity.ok(storyReportService.getPendingReports());
    }

    @GetMapping("/{reportId}")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    @Operation(
            summary = "Get story report by external id",
            description = "Retrieves a specific story report.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Story report retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Story report not found", content = @Content)
    })
    public ResponseEntity<StoryReportResponseDto> getReportById(
            @Parameter(description = "External UUID of the story report", required = true)
            @PathVariable UUID reportId
    ) {
        return ResponseEntity.ok(storyReportService.getReportById(reportId));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Create a story report",
            description = "Creates a report for a story on behalf of the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Story report created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid report request", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "Story not found", content = @Content)
    })
    public ResponseEntity<StoryReportResponseDto> createReport(
            @Valid @RequestBody StoryReportCreateRequestDto dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(storyReportService.createReport(dto));
    }

    @PatchMapping("/{reportId}/approve")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    @Operation(
            summary = "Approve a story report",
            description = "Approves a story report. Accessible only to moderators and administrators.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Story report approved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid moderation request", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "Story report not found", content = @Content)
    })
    public ResponseEntity<StoryReportResponseDto> approveReport(
            @Parameter(description = "External UUID of the story report", required = true)
            @PathVariable UUID reportId,
            @Valid @RequestBody StoryReportModerationRequestDto dto
    ) {
        return ResponseEntity.ok(
                storyReportService.approveReport(reportId, dto)
        );
    }

    @PatchMapping("/{reportId}/reject")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public ResponseEntity<StoryReportResponseDto> rejectReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody StoryReportModerationRequestDto dto
    ) {
        return ResponseEntity.ok(
                storyReportService.rejectReport(reportId, dto)
        );
    }

    @PatchMapping("/{reportId}/restore")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
    public ResponseEntity<Void> restoreStory(
            @PathVariable UUID reportId
    ) {
        storyReportService.restoreStory(reportId);
        return ResponseEntity.noContent().build();
    }
}
