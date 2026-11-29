package com.grupo3.BookVerse.features.chapternotifications;

import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chapter-notifications")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class ChapterNotificationController {
    private final ChapterNotificationService service;

    @GetMapping
    public List<ChapterNotificationService.Notice> list(@AuthenticationPrincipal UserEntity user) {
        return service.list(user);
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal UserEntity user, @PathVariable UUID id) {
        service.markRead(user, id);
        return ResponseEntity.noContent().build();
    }
}
