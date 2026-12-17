package com.campus.evaluation.dto;

import java.time.LocalDateTime;

public record AttachmentDto(
        Long id,
        String originalFileName,
        String contentType,
        long sizeBytes,
        LocalDateTime uploadedAt,
        String downloadUrl
) {
}
