package com.grupo3.BookVerse.features.friends.controller;

import com.grupo3.BookVerse.features.friends.dto.FriendshipDto;
import com.grupo3.BookVerse.features.friends.service.FriendshipServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/friendships")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(
        name = "Friendships",
        description = "Endpoints for managing friendships and friendship requests"
)
public class FriendshipController {

    private final FriendshipServiceImpl service;

    @GetMapping("/users/{userId}")
    @Operation(
            summary = "Get friendship relationship",
            description = "Retrieves the friendship relationship between the authenticated user and another user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "FriendshipEntity relationship retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content)
    })
    public FriendshipDto relationship(
            @Parameter(
                    description = "External UUID of the other user",
                    required = true
            )
            @PathVariable UUID userId
    ) {
        return service.relationship(userId);
    }

    @PostMapping("/users/{userId}")
    @Operation(
            summary = "Send friendship request",
            description = "Creates a friendship request from the authenticated user to another user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "FriendshipEntity request created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid friendship request", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content),
            @ApiResponse(responseCode = "409", description = "FriendshipEntity or request already exists", content = @Content)
    })
    public ResponseEntity<FriendshipDto> request(
            @Parameter(
                    description = "External UUID of the user receiving the request",
                    required = true
            )
            @PathVariable UUID userId
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.request(userId));
    }

    @GetMapping("/requests")
    @Operation(
            summary = "Get pending friendship requests",
            description = "Retrieves pending friendship requests for the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "FriendshipEntity requests retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public List<FriendshipDto> pending() {
        return service.pending();
    }

    @GetMapping("/me")
    @Operation(
            summary = "Get my friends",
            description = "Retrieves friendships for the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Friends retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content)
    })
    public List<FriendshipDto> friends() {
        return service.friends();
    }

    @PostMapping("/{id}/accept")
    @Operation(
            summary = "Accept friendship request",
            description = "Accepts a pending friendship request.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "FriendshipEntity request accepted successfully"),
            @ApiResponse(responseCode = "400", description = "FriendshipEntity request cannot be accepted", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "FriendshipEntity request not found", content = @Content)
    })
    public ResponseEntity<Void> accept(
            @PathVariable UUID id
    ) {
        service.respond(id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reject")
    @Operation(
            summary = "Reject friendship request",
            description = "Rejects a pending friendship request.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "FriendshipEntity request rejected successfully"),
            @ApiResponse(responseCode = "400", description = "FriendshipEntity request cannot be rejected", content = @Content),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "FriendshipEntity request not found", content = @Content)
    })
    public ResponseEntity<Void> reject(
            @PathVariable UUID id
    ) {
        service.respond(id, false);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Remove friendship",
            description = "Removes an existing friendship involving the authenticated user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "FriendshipEntity removed successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content),
            @ApiResponse(responseCode = "404", description = "FriendshipEntity not found", content = @Content)
    })
    public ResponseEntity<Void> remove(
            @PathVariable UUID id
    ) {
        service.remove(id);
        return ResponseEntity.noContent().build();
    }
}