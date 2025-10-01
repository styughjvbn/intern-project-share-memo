package com.intern.memo.domain.fileasset;

import java.util.Arrays;
import java.util.List;

public enum FileType {
    IMAGE(List.of("jpg", "webp", "png"), List.of("image/jpeg", "image/png", "image/webp")),
    VIDEO(List.of("mp3"), List.of("audio/mpeg", "audio/mp3")),
    DOCUMENT(List.of("pdf"), List.of("application/pdf")),
    TEXT(List.of("txt"), List.of("text/plain"));

    private final List<String> permittedExtensions;
    private final List<String> permittedMimeTypes;

    FileType(List<String> permittedExtensions, List<String> permittedMimeTypes) {
        this.permittedExtensions = permittedExtensions;
        this.permittedMimeTypes = permittedMimeTypes;
    }

    public static FileType from(String mimeType) {
        return Arrays.stream(values())
                .filter(fileType -> fileType.permittedMimeTypes.contains(mimeType.toLowerCase()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported mimeType: " + mimeType));
    }
}