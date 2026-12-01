package com.grupo3.BookVerse.features.readingGoals.controller;

import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeResponseDto;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingChallengeService;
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
@RequestMapping("/api/reading-challenges")
@RequiredArgsConstructor
@Tag(
        name = "Reading Challenges",
        description = "Endpoints for managing personal thematic reading challenges"
)
public class ReadingChallengeController {

    private final ReadingChallengeService readingChallengeService;

    @GetMapping("/themes")
    @PreAuthorize("isAuthenticated()")
    public List<String> getAvailableThemes(@RequestParam com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType type) {
        return readingChallengeService.getAvailableThemes(type);
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Create a reading challenge",
            description = "Creates a personal thematic reading challenge whose progress is calculated automatically from completed readings.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Reading challenge created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid reading challenge", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public ResponseEntity<ReadingChallengeResponseDto> createChallenge(
            @Valid @RequestBody ReadingChallengeRequestDto requestDto
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        readingChallengeService
                                .createChallenge(requestDto)
                );
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get my reading challenges",
            description = "Retrieves the authenticated user's thematic reading challenges with their calculated progress.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading challenges retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public ResponseEntity<List<ReadingChallengeResponseDto>>
    getMyChallenges() {
        return ResponseEntity.ok(
                readingChallengeService
                        .getMyChallenges()
        );
    }

    @GetMapping("/{challengeId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Get reading challenge",
            description = "Retrieves one thematic reading challenge belonging to the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reading challenge retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "Reading challenge not found", content = @Content)
    })
    public ResponseEntity<ReadingChallengeResponseDto> getChallenge(
            @Parameter(
                    description = "External UUID of the reading challenge",
                    required = true
            )
            @PathVariable UUID challengeId
    ) {
        return ResponseEntity.ok(
                readingChallengeService
                        .getChallenge(challengeId)
        );
    }

    @DeleteMapping("/{challengeId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Delete reading challenge",
            description = "Deletes a thematic reading challenge belonging to the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Reading challenge deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "Reading challenge not found", content = @Content)
    })
    public ResponseEntity<Void> deleteChallenge(
            @Parameter(
                    description = "External UUID of the reading challenge",
                    required = true
            )
            @PathVariable UUID challengeId
    ) {
        readingChallengeService
                .deleteChallenge(challengeId);

        return ResponseEntity.noContent().build();
    }
}
