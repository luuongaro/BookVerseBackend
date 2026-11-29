package com.grupo3.BookVerse.features.users.dto;

import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import java.util.UUID;

public record PublicLibraryItemDto(UUID id, String type, String title, String author,
                                   String thumbnailUrl, ReadingStatusEnum status) {}
