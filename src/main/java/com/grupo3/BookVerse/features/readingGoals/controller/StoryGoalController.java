package com.grupo3.BookVerse.features.readingGoals.controller;
import com.grupo3.BookVerse.features.readingGoals.dto.StoryGoalDto;
import com.grupo3.BookVerse.features.readingGoals.service.impl.StoryGoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/story-goals") @RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class StoryGoalController {
    private final StoryGoalService service;
    @GetMapping("/{year}") public StoryGoalDto get(@PathVariable int year) { return service.get(year); }
    @PutMapping("/{year}") public StoryGoalDto save(@PathVariable int year, @Valid @RequestBody StoryGoalDto.Request request) { return service.save(year, request.target()); }
}
