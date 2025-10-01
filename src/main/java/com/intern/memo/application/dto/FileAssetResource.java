package com.intern.memo.application.dto;


import com.intern.memo.domain.fileasset.FileAsset;
import lombok.AccessLevel;
import lombok.Builder;
import org.springframework.core.io.Resource;

@Builder(access = AccessLevel.PRIVATE)
public record FileAssetResource(
        String filename,
        String contentType,
        Long fileSize,
        Resource resource
) {
    public static FileAssetResource of(FileAsset fileAsset, Resource resource) {
        return FileAssetResource.builder()
                .filename(fileAsset.getFileName())
                .contentType(fileAsset.getMimeType())
                .fileSize(fileAsset.getFileSize())
                .resource(resource)
                .build();
    }
}
