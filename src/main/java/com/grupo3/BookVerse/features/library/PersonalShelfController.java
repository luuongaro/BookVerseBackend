package com.grupo3.BookVerse.features.library;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reading-statuses/me/shelf")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PersonalShelfController {
    private final PersonalShelfService service;
    @GetMapping public PersonalShelfDto getShelf() { return service.getShelf(); }
}
