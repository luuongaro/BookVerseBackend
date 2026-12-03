package com.grupo3.BookVerse.features.users.dto;

import java.util.UUID;

public record ProfileGroupDto(
        UUID idExternal,
        String name,
        long memberCount
) {}
