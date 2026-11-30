package com.grupo3.BookVerse.features.readingGoals.controller;

import com.grupo3.BookVerse.features.readingGoals.dto.MonthlyReadingRecapDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalResponseDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingStreakResponseDto;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingActivityService;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingGoalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reading-goals")
@RequiredArgsConstructor
@Tag(
        name = "Reading Goals",
        description = "Endpoints for managing personal annual reading goals, monthly reading recaps, and reading streaks"
)
public class ReadingGoalController {

    private final ReadingGoalService readingGoalService;
    private final ReadingActivityService readingActivityService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Create an annual reading goal",
            description = "Creates a personal annual book reading goal for the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Reading goal created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid reading goal", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "409", description = "Reading goal already exists for the selected year", content = @Content)
    })
    public ResponseEntity<ReadingGoalResponseDto> createGoal(
            @Valid @RequestBody ReadingGoalRequestDto requestDto
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(readingGoalService.createGoal(requestDto));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get my annual reading goals",
            description = "Retrieves the authenticated user's annual reading goals and their automatically calculated progress.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading goals retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public ResponseEntity<List<ReadingGoalResponseDto>> getMyGoals() {
        return ResponseEntity.ok(
                readingGoalService.getMyGoals()
        );
    }

    @GetMapping("/{year}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get annual reading goal by year",
            description = "Retrieves the authenticated user's reading goal and calculated progress for a specific year.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading goal retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "Reading goal not found", content = @Content)
    })
    public ResponseEntity<ReadingGoalResponseDto> getGoalByYear(
            @Parameter(
                    description = "Year of the reading goal",
                    required = true,
                    example = "2026"
            )
            @PathVariable Integer year
    ) {
        return ResponseEntity.ok(
                readingGoalService.getGoalByYear(year)
        );
    }

    @PutMapping("/{year}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Update an annual reading goal",
            description = "Updates the target number of books for an existing annual reading goal. The year cannot be changed.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading goal updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid reading goal or year", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "Reading goal not found", content = @Content)
    })
    public ResponseEntity<ReadingGoalResponseDto> updateGoal(
            @Parameter(
                    description = "Year of the reading goal",
                    required = true,
                    example = "2026"
            )
            @PathVariable Integer year,
            @Valid @RequestBody ReadingGoalRequestDto requestDto
    ) {
        return ResponseEntity.ok(
                readingGoalService.updateGoal(
                        year,
                        requestDto
                )
        );
    }

    @GetMapping("/recap/{year}/{month}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get monthly reading recap",
            description = "Retrieves a paginated and lightweight summary of books completed by the authenticated user during a specific month.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Monthly reading recap retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid year or month",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Unauthorized",
                    content = @Content
            )
    })
    public ResponseEntity<MonthlyReadingRecapDto> getMonthlyRecap(
            @PathVariable Integer year,
            @PathVariable Integer month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(
                readingGoalService.getMonthlyRecap(
                        year,
                        month,
                        PageRequest.of(
                                Math.max(0, page),
                                Math.max(1, Math.min(24, size))
                        )
                )
        );
    }

    @GetMapping("/streak")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get my reading streak",
            description = "Retrieves the authenticated user's current reading streak, longest streak, total active reading days, and last activity date.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading streak retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public ResponseEntity<ReadingStreakResponseDto> getMyStreak() {
        return ResponseEntity.ok(
                readingActivityService.getMyStreak()
        );
    }
}